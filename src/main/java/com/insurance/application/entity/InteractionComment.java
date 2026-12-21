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
@Table(name = "interaction_comments")
public class InteractionComment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "interaction_id")
    private Interaction interaction;

    @Column(name = "author", nullable = false, length = 50)
    private String author;

    @Column(name = "comment_text", nullable = false, length = 2000)
    private String commentText;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected InteractionComment() {
        // required by JPA
    }

    public Long getId() { return id; }

    public Interaction getInteraction() { return interaction; }

    public void setInteraction(Interaction interaction) { this.interaction = interaction; }

    public String getAuthor() { return author; }

    public void setAuthor(String author) { this.author = author; }

    public String getCommentText() { return commentText; }

    public void setCommentText(String commentText) { this.commentText = commentText; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public static InteractionComment create() { return new InteractionComment(); }

}
