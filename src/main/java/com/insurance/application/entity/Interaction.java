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
@Table(name = "interactions")
public class Interaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reference_number", nullable = false, unique = true, length = 30)
    private String referenceNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 20)
    private InteractionChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private InteractionCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private InteractionStatus status;

    @Column(name = "subject", nullable = false, length = 150)
    private String subject;

    @Column(name = "concern", nullable = false, length = 2000)
    private String concern;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to_id")
    private User assignedTo;

    @Column(name = "follow_up_date")
    private LocalDate followUpDate;

    @Column(name = "resolution", length = 2000)
    private String resolution;

    @Column(name = "created_by", nullable = false, length = 50)
    private String createdBy;

    @OneToMany(mappedBy = "interaction")
    @OrderBy("createdAt DESC, id DESC")
    private List<InteractionComment> comments = new ArrayList<>();

    @OneToMany(mappedBy = "interaction")
    @OrderBy("changedAt DESC, id DESC")
    private List<InteractionStatusHistory> history = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Interaction() {
        // required by JPA
    }

    public Long getId() { return id; }

    public String getReferenceNumber() { return referenceNumber; }

    public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }

    public Customer getCustomer() { return customer; }

    public void setCustomer(Customer customer) { this.customer = customer; }

    public InteractionChannel getChannel() { return channel; }

    public void setChannel(InteractionChannel channel) { this.channel = channel; }

    public InteractionCategory getCategory() { return category; }

    public void setCategory(InteractionCategory category) { this.category = category; }

    public InteractionStatus getStatus() { return status; }

    public void setStatus(InteractionStatus status) { this.status = status; }

    public String getSubject() { return subject; }

    public void setSubject(String subject) { this.subject = subject; }

    public String getConcern() { return concern; }

    public void setConcern(String concern) { this.concern = concern; }

    public User getAssignedTo() { return assignedTo; }

    public void setAssignedTo(User assignedTo) { this.assignedTo = assignedTo; }

    public LocalDate getFollowUpDate() { return followUpDate; }

    public void setFollowUpDate(LocalDate followUpDate) { this.followUpDate = followUpDate; }

    public String getResolution() { return resolution; }

    public void setResolution(String resolution) { this.resolution = resolution; }

    public String getCreatedBy() { return createdBy; }

    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public List<InteractionComment> getComments() { return comments; }

    public void setComments(List<InteractionComment> comments) { this.comments = comments; }

    public List<InteractionStatusHistory> getHistory() { return history; }

    public void setHistory(List<InteractionStatusHistory> history) { this.history = history; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public static Interaction create() { return new Interaction(); }

}
