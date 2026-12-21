package com.insurance.application.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import com.insurance.application.enums.*;
import jakarta.persistence.*;

@Entity
@Table(name = "claim_status_history")
public class ClaimStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "claim_id")
    private Claim claim;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 40)
    private ClaimStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 40)
    private ClaimStatus toStatus;

    @Column(name = "changed_by", nullable = false, length = 50)
    private String changedBy;

    @Column(name = "remarks", length = 1000)
    private String remarks;

    @CreationTimestamp
    @Column(name = "changed_at", nullable = false, updatable = false)
    private LocalDateTime changedAt;

    protected ClaimStatusHistory() {
        // required by JPA
    }

    public Long getId() { return id; }

    public Claim getClaim() { return claim; }

    public void setClaim(Claim claim) { this.claim = claim; }

    public ClaimStatus getFromStatus() { return fromStatus; }

    public void setFromStatus(ClaimStatus fromStatus) { this.fromStatus = fromStatus; }

    public ClaimStatus getToStatus() { return toStatus; }

    public void setToStatus(ClaimStatus toStatus) { this.toStatus = toStatus; }

    public String getChangedBy() { return changedBy; }

    public void setChangedBy(String changedBy) { this.changedBy = changedBy; }

    public String getRemarks() { return remarks; }

    public void setRemarks(String remarks) { this.remarks = remarks; }

    public LocalDateTime getChangedAt() { return changedAt; }

    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }

    public static ClaimStatusHistory create() { return new ClaimStatusHistory(); }

}
