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
@Table(name = "interaction_status_history")
public class InteractionStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "interaction_id")
    private Interaction interaction;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 30)
    private InteractionStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 30)
    private InteractionStatus toStatus;

    @Column(name = "changed_by", nullable = false, length = 50)
    private String changedBy;

    @Column(name = "note", length = 1000)
    private String note;

    @CreationTimestamp
    @Column(name = "changed_at", nullable = false, updatable = false)
    private LocalDateTime changedAt;

    protected InteractionStatusHistory() {
        // required by JPA
    }

    public Long getId() { return id; }

    public Interaction getInteraction() { return interaction; }

    public void setInteraction(Interaction interaction) { this.interaction = interaction; }

    public InteractionStatus getFromStatus() { return fromStatus; }

    public void setFromStatus(InteractionStatus fromStatus) { this.fromStatus = fromStatus; }

    public InteractionStatus getToStatus() { return toStatus; }

    public void setToStatus(InteractionStatus toStatus) { this.toStatus = toStatus; }

    public String getChangedBy() { return changedBy; }

    public void setChangedBy(String changedBy) { this.changedBy = changedBy; }

    public String getNote() { return note; }

    public void setNote(String note) { this.note = note; }

    public LocalDateTime getChangedAt() { return changedAt; }

    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }

    public static InteractionStatusHistory create() { return new InteractionStatusHistory(); }

}
