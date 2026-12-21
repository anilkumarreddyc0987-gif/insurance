package com.insurance.application.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.application.entity.InteractionComment;

public interface InteractionCommentRepository extends JpaRepository<InteractionComment, Long> {
}
