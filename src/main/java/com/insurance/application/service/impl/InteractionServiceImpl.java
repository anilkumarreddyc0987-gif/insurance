package com.insurance.application.service.impl;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.application.dto.*;
import com.insurance.application.dto.Views.*;
import com.insurance.application.entity.*;
import com.insurance.application.enums.InteractionStatus;
import com.insurance.application.exception.BusinessRuleException;
import com.insurance.application.exception.ResourceNotFoundException;
import com.insurance.application.repository.*;
import com.insurance.application.service.AuditService;
import com.insurance.application.service.InteractionService;
import com.insurance.application.util.CurrentUser;
import com.insurance.application.util.Labels;
import org.springframework.security.access.AccessDeniedException;

@Service
public class InteractionServiceImpl implements InteractionService {

    private final InteractionRepository interactions;
    private final CustomerRepository customers;
    private final UserRepository users;
    private final InteractionCommentRepository comments;
    private final InteractionStatusHistoryRepository history;
    private final AuditService audit;

    public InteractionServiceImpl(InteractionRepository interactions, CustomerRepository customers, UserRepository users,
                                  InteractionCommentRepository comments, InteractionStatusHistoryRepository history,
                                  AuditService audit) {
        this.interactions = interactions;
        this.customers = customers;
        this.users = users;
        this.comments = comments;
        this.history = history;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InteractionSummary> search(InteractionSearchForm criteria, Pageable pageable) {
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        return interactions.findAll(InteractionSpecifications.from(criteria), sorted).map(Mappers::interaction);
    }

    @Override
    @Transactional(readOnly = true)
    public InteractionDetail getDetail(Long id) {
        Interaction i = find(id);
        List<InteractionStatus> next = i.getStatus() == InteractionStatus.CLOSED ? List.of()
                : Arrays.stream(InteractionStatus.values()).filter(s -> i.getStatus().canMoveTo(s)).toList();
        return new InteractionDetail(i.getId(), i.getReferenceNumber(), i.getCustomer().getId(),
                i.getCustomer().getCustomerNumber(), Mappers.fullName(i.getCustomer()), i.getChannel(), i.getCategory(),
                i.getStatus(), i.getSubject(), i.getConcern(),
                i.getAssignedTo() == null ? null : i.getAssignedTo().getId(),
                i.getAssignedTo() == null ? null : i.getAssignedTo().getFullName(), i.getFollowUpDate(),
                i.getResolution(), i.getCreatedBy(), i.getCreatedAt(),
                i.getComments().stream().map(c -> new CommentView(c.getAuthor(), c.getCommentText(), c.getCreatedAt())).toList(),
                i.getHistory().stream().map(h -> new InteractionHistoryEntry(h.getFromStatus(), h.getToStatus(),
                        h.getChangedBy(), h.getNote(), h.getChangedAt())).toList(),
                next);
    }

    @Override
    @Transactional
    public Long create(InteractionForm form) {
        Customer customer = customers.findById(form.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        Interaction i = Interaction.create();
        i.setReferenceNumber("TMP-" + UUID.randomUUID().toString().substring(0, 20));
        i.setCustomer(customer);
        i.setChannel(form.getChannel());
        i.setCategory(form.getCategory());
        i.setStatus(InteractionStatus.OPEN);
        i.setSubject(form.getSubject().trim());
        i.setConcern(form.getConcern().trim());
        i.setFollowUpDate(form.getFollowUpDate());
        i.setCreatedBy(CurrentUser.username());
        if (form.getAssignedToId() != null) {
            i.setAssignedTo(findUser(form.getAssignedToId()));
        }
        interactions.save(i);
        i.setReferenceNumber(String.format("INT-%06d", i.getId()));
        record(i, null, InteractionStatus.OPEN, "Interaction recorded");
        audit.log("INTERACTION_CREATED", "Interaction", i.getId(), i.getCategory().name());
        return i.getId();
    }

    @Override
    @Transactional
    public void changeStatus(Long id, InteractionStatusForm form) {
        Interaction i = find(id);
        InteractionStatus from = i.getStatus();
        InteractionStatus to = form.getNewStatus();
        if (!from.canMoveTo(to)) {
            throw new BusinessRuleException(from == InteractionStatus.CLOSED
                    ? "A closed interaction cannot be changed." : "The interaction is already " + Labels.of(to).toLowerCase() + ".");
        }
        if (to.requiresResolution()) {
            String resolution = form.getResolution() == null ? "" : form.getResolution().trim();
            if (resolution.isEmpty()) {
                throw new BusinessRuleException("Record the resolution details before resolving or closing.");
            }
            i.setResolution(resolution);
        }
        if (to == InteractionStatus.ESCALATED && isBlank(form.getNote())) {
            throw new BusinessRuleException("Give a reason when escalating.");
        }
        if (form.getFollowUpDate() != null) {
            i.setFollowUpDate(form.getFollowUpDate());
        }
        if (to.isFinished()) {
            i.setFollowUpDate(null);
        } else if (from.isFinished()) {
            i.setResolution(null); // reopened: the earlier resolution no longer applies
        }
        i.setStatus(to);
        record(i, from, to, isBlank(form.getNote()) ? null : form.getNote().trim());
        audit.log("INTERACTION_STATUS_CHANGED", "Interaction", i.getId(), from + " -> " + to);
    }

    @Override
    @Transactional
    public void escalate(Long id, String reason) {
        InteractionStatusForm form = new InteractionStatusForm();
        form.setNewStatus(InteractionStatus.ESCALATED);
        form.setNote(reason);
        changeStatus(id, form);
    }

    @Override
    @Transactional
    public void assign(Long id, Long assigneeId) {
        Interaction i = find(id);
        if (i.getStatus() == InteractionStatus.CLOSED) {
            throw new BusinessRuleException("A closed interaction cannot be changed.");
        }
        User current = i.getAssignedTo();
        boolean mayReassign = CurrentUser.hasAnyRole("SUPERVISOR", "ADMIN") || current == null
                || current.getUsername().equals(CurrentUser.username());
        if (!mayReassign) {
            throw new AccessDeniedException("Only the assigned agent, a supervisor or an administrator can reassign this interaction.");
        }
        User user = assigneeId == null ? null : findUser(assigneeId);
        i.setAssignedTo(user);
        record(i, i.getStatus(), i.getStatus(), user == null ? "Unassigned" : "Assigned to " + user.getFullName());
        audit.log("INTERACTION_ASSIGNED", "Interaction", i.getId(), user == null ? "unassigned" : user.getUsername());
    }

    @Override
    @Transactional
    public CommentView addComment(Long id, String text) {
        Interaction i = find(id);
        if (i.getStatus() == InteractionStatus.CLOSED) {
            throw new BusinessRuleException("Comments cannot be added to a closed interaction.");
        }
        InteractionComment c = InteractionComment.create();
        c.setInteraction(i);
        c.setAuthor(CurrentUser.username());
        c.setCommentText(text.trim());
        comments.saveAndFlush(c);
        audit.log("INTERACTION_COMMENT_ADDED", "Interaction", i.getId(), null);
        return new CommentView(c.getAuthor(), c.getCommentText(), c.getCreatedAt());
    }

    private Interaction find(Long id) {
        return interactions.findById(id).orElseThrow(() -> new ResourceNotFoundException("Interaction not found"));
    }

    private User findUser(Long id) {
        return users.findById(id).filter(User::isEnabled)
                .orElseThrow(() -> new BusinessRuleException("The selected agent is not available."));
    }

    private void record(Interaction i, InteractionStatus from, InteractionStatus to, String note) {
        InteractionStatusHistory h = InteractionStatusHistory.create();
        h.setInteraction(i);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setChangedBy(CurrentUser.username());
        h.setNote(note);
        history.save(h);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
