package com.insurance.application.service.impl;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import org.springframework.core.io.PathResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.insurance.application.dto.*;
import com.insurance.application.dto.Views.*;
import com.insurance.application.entity.*;
import com.insurance.application.enums.ClaimStatus;
import com.insurance.application.enums.EligibilityResult;
import com.insurance.application.exception.BusinessRuleException;
import com.insurance.application.exception.ResourceNotFoundException;
import com.insurance.application.repository.*;
import com.insurance.application.service.AuditService;
import com.insurance.application.service.ClaimService;
import com.insurance.application.util.CsvUtil;
import com.insurance.application.enums.PolicyStatus;
import com.insurance.application.util.CurrentUser;
import com.insurance.application.util.Labels;

@Service
public class ClaimServiceImpl implements ClaimService {

    private final ClaimRepository claims;
    private final CustomerRepository customers;
    private final PolicyRepository policies;
    private final VehicleRepository vehicles;
    private final UserRepository users;
    private final ClaimStatusHistoryRepository historyRepository;
    private final ClaimDocumentRepository documentRepository;
    private final DocumentStorage storage;
    private final AuditService audit;
    private final EligibilityEngine engine;

    public ClaimServiceImpl(ClaimRepository claims, CustomerRepository customers, PolicyRepository policies,
                            VehicleRepository vehicles, UserRepository users,
                            ClaimStatusHistoryRepository historyRepository,
                            ClaimDocumentRepository documentRepository, DocumentStorage storage, AuditService audit,
                            EligibilityEngine engine) {
        this.claims = claims;
        this.customers = customers;
        this.policies = policies;
        this.vehicles = vehicles;
        this.users = users;
        this.historyRepository = historyRepository;
        this.documentRepository = documentRepository;
        this.storage = storage;
        this.audit = audit;
        this.engine = engine;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ClaimSummary> search(ClaimSearchForm criteria, Pageable pageable) {
        Pageable sorted = org.springframework.data.domain.PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        return claims.findAll(ClaimSpecifications.from(criteria), sorted).map(Mappers::claim);
    }

    @Override
    @Transactional(readOnly = true)
    public ClaimDetail getDetail(Long id) {
        Claim c = find(id);
        List<ClaimStatus> next = List.copyOf(c.getStatus().allowedNext());
        boolean canDecide = CurrentUser.canDecideClaims();
        BigDecimal deductible = c.getPolicy().getDeductible();
        BigDecimal netPayable = c.getApprovedAmount() == null || deductible == null ? null
                : c.getApprovedAmount().subtract(deductible).max(BigDecimal.ZERO);
        return new ClaimDetail(c.getId(), c.getClaimNumber(), c.getCustomer().getId(), c.getCustomer().getCustomerNumber(),
                Mappers.fullName(c.getCustomer()), c.getPolicy().getPolicyNumber(), c.getVehicle().getRegistrationNumber(),
                c.getVehicle().getMake() + " " + c.getVehicle().getModel(), c.getIncidentDate(), c.getDescription(),
                c.getRequestedAmount(), c.getApprovedAmount(), c.getStatus(),
                c.getAssignedTo() == null ? null : c.getAssignedTo().getId(),
                c.getAssignedTo() == null ? null : c.getAssignedTo().getFullName(), c.getInternalRemarks(),
                c.getCreatedAt(),
                c.getDocuments().stream().map(d -> new DocumentView(d.getId(), d.getOriginalFilename(), d.getContentType(),
                        d.getSizeBytes(), d.getUploadedBy(), d.getUploadedAt())).toList(),
                c.getHistory().stream().map(h -> new ClaimHistoryEntry(h.getFromStatus(), h.getToStatus(),
                        h.getChangedBy(), h.getRemarks(), h.getChangedAt())).toList(),
                next, canDecide, c.getServiceType(), c.getEligibilityResult(), deductible, netPayable);
    }

    @Override
    @Transactional
    public Long register(ClaimForm form) {
        Customer customer = customers.findById(form.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        Policy policy = policies.findById(form.getPolicyId())
                .orElseThrow(() -> new ResourceNotFoundException("Policy not found"));
        Vehicle vehicle = vehicles.findById(form.getVehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
        if (policy.getCategory() != com.insurance.application.enums.InsuranceCategory.VEHICLE) {
            throw new BusinessRuleException("Claims and eligibility checks currently support vehicle insurance only.");
        }
        if (!policy.getCustomer().getId().equals(customer.getId())) {
            throw new BusinessRuleException("The policy does not belong to the selected customer.");
        }
        if (policy.getVehicles().stream().noneMatch(v -> v.getId().equals(vehicle.getId()))) {
            throw new BusinessRuleException("The vehicle is not covered by the selected policy.");
        }
        if (policy.getStatus() != PolicyStatus.ACTIVE) {
            throw new BusinessRuleException("A claim cannot be registered on a policy that is " + Labels.of(policy.getStatus()).toLowerCase() + ".");
        }
        if (form.getIncidentDate().isBefore(policy.getStartDate()) || form.getIncidentDate().isAfter(policy.getExpiryDate())) {
            throw new BusinessRuleException("The incident date is outside the policy period.");
        }

        if (claims.existsByVehicleIdAndIncidentDateAndStatusNotIn(vehicle.getId(), form.getIncidentDate(),
                EnumSet.of(ClaimStatus.CANCELLED, ClaimStatus.REJECTED))) {
            throw new BusinessRuleException("A claim for this vehicle on " + form.getIncidentDate()
                    + " already exists. Check the customer's claims before registering another.");
        }
        EligibilityEngine.Evaluation evaluation = engine.evaluate(new EligibilityEngine.Input(
                policy.getStatus(), policy.getStartDate(), policy.getExpiryDate(), policy.getPaymentStatus(),
                Mappers.services(policy.getCoverageTypes()), Mappers.services(policy.getExclusions()),
                policy.getDeductible(), claims.countOpenByPolicy(policy.getId()), true,
                form.getServiceType(), LocalDate.now()));
        if (evaluation.result() == EligibilityResult.NOT_ELIGIBLE) {
            String reasons = evaluation.checks().stream()
                    .filter(c -> c.result() == EligibilityResult.NOT_ELIGIBLE)
                    .map(c -> c.explanation()).reduce((a, b) -> a + " " + b).orElse("");
            throw new BusinessRuleException("This claim cannot be registered. " + reasons);
        }

        Claim claim = Claim.create();
        claim.setServiceType(form.getServiceType());
        claim.setEligibilityResult(evaluation.result());
        claim.setClaimNumber("TMP-" + UUID.randomUUID().toString().substring(0, 20));
        claim.setCustomer(customer);
        claim.setPolicy(policy);
        claim.setVehicle(vehicle);
        claim.setIncidentDate(form.getIncidentDate());
        claim.setDescription(form.getDescription().trim());
        claim.setRequestedAmount(form.getRequestedAmount());
        claim.setStatus(ClaimStatus.SUBMITTED);
        if (form.getAssignedToId() != null) {
            claim.setAssignedTo(findUser(form.getAssignedToId()));
        }
        claims.save(claim);
        claim.setClaimNumber(String.format("CLM-%06d", claim.getId()));

        recordHistory(claim, null, ClaimStatus.SUBMITTED, evaluation.result() == EligibilityResult.PENDING_REVIEW
                ? "Claim registered. Eligibility needs review before approval." : "Claim registered");
        audit.log("CLAIM_REGISTERED", "Claim", claim.getId(), claim.getClaimNumber());
        return claim.getId();
    }

    @Override
    @Transactional
    public void changeStatus(Long claimId, ClaimStatusForm form) {
        Claim claim = find(claimId);
        ClaimStatus from = claim.getStatus();
        ClaimStatus to = form.getNewStatus();

        if (to != null && to.isDecision() && !CurrentUser.canDecideClaims()) {
            throw new AccessDeniedException("Only a supervisor or administrator can approve or reject claims.");
        }
        if (!from.canMoveTo(to)) {
            throw new BusinessRuleException("A claim cannot move from " + Labels.of(from) + " to " + Labels.of(to) + ".");
        }
        String remarks = form.getRemarks() == null ? "" : form.getRemarks().trim();
        switch (to) {
            case APPROVED -> {
                BigDecimal approved = form.getApprovedAmount();
                if (approved == null || approved.signum() <= 0) {
                    throw new BusinessRuleException("Enter the approved amount.");
                }
                if (approved.compareTo(claim.getPolicy().getCoverageLimit()) > 0) {
                    throw new BusinessRuleException("The approved amount exceeds the policy coverage limit.");
                }
                BigDecimal committed = claims.sumCommittedByPolicy(claim.getPolicy().getId(), claim.getId() == null ? -1L : claim.getId());
                if (committed != null && committed.add(approved).compareTo(claim.getPolicy().getCoverageLimit()) > 0) {
                    throw new BusinessRuleException("Approving this amount would take total payouts on the policy above the coverage limit ("
                            + committed + " already approved).");
                }
                if (claim.getRequestedAmount() != null && approved.compareTo(claim.getRequestedAmount()) > 0) {
                    throw new BusinessRuleException("The approved amount cannot exceed the requested amount.");
                }
                claim.setApprovedAmount(approved);
            }
            case REJECTED, ADDITIONAL_INFORMATION_REQUIRED, CANCELLED -> {
                if (remarks.isEmpty()) {
                    throw new BusinessRuleException("Remarks are required for this status change.");
                }
            }
            default -> { /* no extra rule */ }
        }
        claim.setStatus(to);
        recordHistory(claim, from, to, remarks.isEmpty() ? null : remarks);
        audit.log("CLAIM_STATUS_CHANGED", "Claim", claim.getId(), from + " -> " + to);
    }

    @Override
    @Transactional
    public void addRemark(Long claimId, String remark) {
        Claim claim = find(claimId);
        requireOpen(claim);
        String line = "[" + LocalDateTime.now().withNano(0) + " " + CurrentUser.username() + "] " + remark.trim();
        claim.setInternalRemarks(claim.getInternalRemarks() == null ? line : claim.getInternalRemarks() + "\n" + line);
        audit.log("CLAIM_REMARK_ADDED", "Claim", claim.getId(), null);
    }

    @Override
    @Transactional
    public void assign(Long claimId, Long assigneeId) {
        Claim claim = find(claimId);
        requireOpen(claim);
        User current = claim.getAssignedTo();
        boolean mayReassign = CurrentUser.canDecideClaims() || current == null
                || current.getUsername().equals(CurrentUser.username());
        if (!mayReassign) {
            throw new AccessDeniedException("Only the assigned agent, a supervisor or an administrator can reassign this claim.");
        }
        User user = assigneeId == null ? null : findUser(assigneeId);
        claim.setAssignedTo(user);
        recordHistory(claim, claim.getStatus(), claim.getStatus(),
                user == null ? "Claim unassigned" : "Assigned to " + user.getFullName());
        audit.log("CLAIM_ASSIGNED", "Claim", claim.getId(), user == null ? "unassigned" : user.getUsername());
    }

    @Override
    @Transactional
    public void uploadDocument(Long claimId, MultipartFile file) {
        Claim claim = find(claimId);
        requireOpen(claim);
        DocumentStorage.Stored stored = storage.store(file);
        try {
            ClaimDocument doc = ClaimDocument.create();
            doc.setClaim(claim);
            doc.setOriginalFilename(stored.originalName());
            doc.setStoredFilename(stored.storedName());
            doc.setContentType(stored.contentType());
            doc.setSizeBytes(stored.size());
            doc.setUploadedBy(CurrentUser.username());
            documentRepository.save(doc);
            audit.log("CLAIM_DOCUMENT_UPLOADED", "Claim", claim.getId(), "document " + doc.getId());
        } catch (RuntimeException e) {
            storage.delete(stored.storedName()); // do not leave an orphan file behind
            throw e;
        }
    }

    @Override
    @Transactional
    public DocumentDownload loadDocument(Long claimId, Long documentId) {
        ClaimDocument doc = documentRepository.findById(documentId)
                .filter(d -> d.getClaim().getId().equals(claimId))
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        Path path = storage.resolve(doc.getStoredFilename());
        if (!Files.isReadable(path)) {
            throw new ResourceNotFoundException("The stored file is no longer available");
        }
        audit.log("CLAIM_DOCUMENT_DOWNLOADED", "Claim", claimId, "document " + documentId);
        return new DocumentDownload(new PathResource(path), doc.getOriginalFilename(), doc.getContentType());
    }

    @Override
    @Transactional
    public String exportCsv(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new BusinessRuleException("The start date must not be after the end date.");
        }
        List<Claim> rows = claims.findAll(ClaimSpecifications.createdBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay()),
                Sort.by("createdAt"));
        StringBuilder csv = new StringBuilder("Claim number,Customer number,Policy number,Vehicle,Incident date,Requested,Approved,Status,Created\n");
        for (Claim c : rows) {
            csv.append(CsvUtil.row(c.getClaimNumber(), c.getCustomer().getCustomerNumber(), c.getPolicy().getPolicyNumber(),
                    c.getVehicle().getRegistrationNumber(), c.getIncidentDate(), c.getRequestedAmount(),
                    c.getApprovedAmount(), c.getStatus(), c.getCreatedAt()));
        }
        audit.log("CLAIMS_EXPORTED", "Claim", null, rows.size() + " rows");
        return csv.toString();
    }

    private static void requireOpen(Claim claim) {
        if (claim.getStatus().isTerminal()) {
            throw new BusinessRuleException("This claim is " + Labels.of(claim.getStatus()).toLowerCase()
                    + " and can no longer be changed.");
        }
    }

    private Claim find(Long id) {
        return claims.findById(id).orElseThrow(() -> new ResourceNotFoundException("Claim not found"));
    }

    private User findUser(Long id) {
        return users.findById(id).filter(User::isEnabled)
                .orElseThrow(() -> new BusinessRuleException("The selected agent is not available."));
    }

    private void recordHistory(Claim claim, ClaimStatus from, ClaimStatus to, String remarks) {
        ClaimStatusHistory h = ClaimStatusHistory.create();
        h.setClaim(claim);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setChangedBy(CurrentUser.username());
        h.setRemarks(remarks);
        historyRepository.save(h);
    }
}
