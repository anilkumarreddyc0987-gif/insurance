package com.insurance.application.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.insurance.application.dto.*;
import com.insurance.application.dto.Views.CommentView;
import com.insurance.application.dto.Views.InteractionDetail;
import com.insurance.application.dto.Views.InteractionSummary;

public interface InteractionService {

    Page<InteractionSummary> search(InteractionSearchForm criteria, Pageable pageable);

    InteractionDetail getDetail(Long id);

    Long create(InteractionForm form);

    void changeStatus(Long id, InteractionStatusForm form);

    /** Escalates an unresolved concern; a reason is mandatory. */
    void escalate(Long id, String reason);

    void assign(Long id, Long assigneeId);

    CommentView addComment(Long id, String text);
}
