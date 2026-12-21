package com.insurance.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.insurance.application.enums.*;

/** Read-only view objects handed to Thymeleaf templates. JPA entities never leave the service layer. */
public final class Views {

    private Views() {
    }

    public record CustomerSummary(Long id, String customerNumber, String fullName, String mobile,
                                  String email, String city) { }

    public record VehicleView(Long id, String registrationNumber, String description, int year, String colour) { }

    public record PolicyView(Long id, String policyNumber, PolicyStatus status, LocalDate startDate,
                             LocalDate expiryDate, PaymentStatus paymentStatus, BigDecimal premium,
                             List<String> coverage, List<String> exclusions, BigDecimal deductible,
                             BigDecimal coverageLimit, List<VehicleView> vehicles, String productName,
                             InsuranceCategory category) { }

    public record ProductView(Long id, String code, InsuranceCategory category, String name, String description, List<String> coverage,
                              List<String> exclusions, BigDecimal deductible, BigDecimal coverageLimit,
                              BigDecimal basePremium, int termMonths, boolean active) { }

    public record CustomerDetail(Long id, String customerNumber, String fullName, String mobile, String email,
                                 String address, List<PolicyView> policies, List<VehicleView> vehicles,
                                 long claimCount, long interactionCount) { }

    public record RuleCheck(String rule, EligibilityResult result, String explanation) { }

    public record EligibilityOutcome(EligibilityResult result, String policyNumber, String vehicle,
                                     ServiceType serviceType, String summary, List<RuleCheck> checks) { }

    public record ClaimSummary(Long id, String claimNumber, String customerName, String policyNumber,
                               String vehicleRegistration, LocalDate incidentDate, BigDecimal requestedAmount,
                               BigDecimal approvedAmount, ClaimStatus status, String assignedTo,
                               LocalDateTime createdAt) { }

    public record DocumentView(Long id, String originalFilename, String contentType, long sizeBytes,
                               String uploadedBy, LocalDateTime uploadedAt) { }

    public record ClaimHistoryEntry(ClaimStatus fromStatus, ClaimStatus toStatus, String changedBy,
                                    String remarks, LocalDateTime changedAt) { }

    public record ClaimDetail(Long id, String claimNumber, Long customerId, String customerNumber,
                              String customerName, String policyNumber, String vehicleRegistration,
                              String vehicleDescription, LocalDate incidentDate, String description,
                              BigDecimal requestedAmount, BigDecimal approvedAmount, ClaimStatus status,
                              Long assignedToId, String assignedTo, String internalRemarks,
                              LocalDateTime createdAt, List<DocumentView> documents,
                              List<ClaimHistoryEntry> history, List<ClaimStatus> allowedNext,
                              boolean canDecide, ServiceType serviceType, EligibilityResult eligibilityResult,
                              BigDecimal deductible, BigDecimal netPayable) { }

    public record ProviderView(Long id, String name, ProviderCategory category, String addressLine, String city,
                               String postalCode, String phone, String email, String workingHours,
                               boolean inNetwork, boolean active) { }

    public record InteractionSummary(Long id, String referenceNumber, String customerName, String customerNumber,
                                     InteractionChannel channel, InteractionCategory category,
                                     InteractionStatus status, String subject, String assignedTo,
                                     LocalDate followUpDate, LocalDateTime createdAt) { }

    public record CommentView(String author, String text, LocalDateTime createdAt) { }

    public record InteractionHistoryEntry(InteractionStatus fromStatus, InteractionStatus toStatus,
                                          String changedBy, String note, LocalDateTime changedAt) { }

    public record InteractionDetail(Long id, String referenceNumber, Long customerId, String customerNumber,
                                    String customerName, InteractionChannel channel,
                                    InteractionCategory category, InteractionStatus status, String subject,
                                    String concern, Long assignedToId, String assignedTo,
                                    LocalDate followUpDate, String resolution, String createdBy,
                                    LocalDateTime createdAt, List<CommentView> comments,
                                    List<InteractionHistoryEntry> history,
                                    List<InteractionStatus> allowedNext) { }

    public record UserView(Long id, String username, String fullName, String email, boolean enabled,
                           List<String> roles) { }

    public record AssigneeOption(Long id, String name) { }

    public record DashboardStats(long customers, long activePolicies, long pendingClaims, long approvedClaims,
                                 long openInteractions, long escalatedInteractions, long pendingFollowUps,
                                 List<ClaimSummary> recentClaims, List<InteractionSummary> recentInteractions,
                                 Map<String, Long> claimsByStatus, Map<String, Long> interactionsByStatus,
                                 long expiringPolicies, long overdueFollowUps,
                                 List<ClaimSummary> myClaims, List<InteractionSummary> myFollowUps) { }

    public record ClaimStatusRow(ClaimStatus status, long count, BigDecimal requested, BigDecimal approved) { }

    public record InteractionMatrixRow(InteractionCategory category, Map<InteractionStatus, Long> counts, long total) { }

    public record ReportData(LocalDate from, LocalDate to, List<ClaimStatusRow> claims,
                             List<InteractionMatrixRow> interactions, long totalClaims, long totalInteractions) { }
}
