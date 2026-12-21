package com.insurance.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.insurance.application.dto.InteractionStatusForm;
import com.insurance.application.entity.Interaction;
import com.insurance.application.entity.InteractionStatusHistory;
import com.insurance.application.enums.InteractionStatus;
import com.insurance.application.exception.BusinessRuleException;
import com.insurance.application.repository.*;
import com.insurance.application.service.impl.InteractionServiceImpl;

class InteractionServiceImplTest {

    private final InteractionRepository interactions = mock(InteractionRepository.class);
    private final InteractionStatusHistoryRepository history = mock(InteractionStatusHistoryRepository.class);
    private final InteractionCommentRepository comments = mock(InteractionCommentRepository.class);
    private InteractionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new InteractionServiceImpl(interactions, mock(CustomerRepository.class), mock(UserRepository.class),
                comments, history, mock(AuditService.class));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("agent", "n/a", List.of()));
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private Interaction interactionIn(InteractionStatus status) {
        Interaction i = Interaction.create();
        i.setStatus(status);
        i.setFollowUpDate(LocalDate.now().plusDays(2));
        when(interactions.findById(5L)).thenReturn(Optional.of(i));
        return i;
    }

    private InteractionStatusForm form(InteractionStatus to, String resolution, String note) {
        InteractionStatusForm f = new InteractionStatusForm();
        f.setNewStatus(to);
        f.setResolution(resolution);
        f.setNote(note);
        return f;
    }

    @Test
    @DisplayName("Resolving needs resolution details, then records history and clears the follow-up")
    void resolveNeedsResolution() {
        Interaction i = interactionIn(InteractionStatus.IN_PROGRESS);
        assertThatThrownBy(() -> service.changeStatus(5L, form(InteractionStatus.RESOLVED, " ", null)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("resolution");
        assertThat(i.getStatus()).isEqualTo(InteractionStatus.IN_PROGRESS);

        service.changeStatus(5L, form(InteractionStatus.RESOLVED, "Sorted", null));
        assertThat(i.getStatus()).isEqualTo(InteractionStatus.RESOLVED);
        assertThat(i.getResolution()).isEqualTo("Sorted");
        assertThat(i.getFollowUpDate()).isNull();
        ArgumentCaptor<InteractionStatusHistory> captor = ArgumentCaptor.forClass(InteractionStatusHistory.class);
        verify(history).save(captor.capture());
        assertThat(captor.getValue().getChangedBy()).isEqualTo("agent");
        assertThat(captor.getValue().getFromStatus()).isEqualTo(InteractionStatus.IN_PROGRESS);
    }

    @Test
    @DisplayName("Escalation needs a reason")
    void escalationNeedsReason() {
        Interaction i = interactionIn(InteractionStatus.OPEN);
        assertThatThrownBy(() -> service.escalate(5L, " ")).isInstanceOf(BusinessRuleException.class);
        service.escalate(5L, "Customer very unhappy");
        assertThat(i.getStatus()).isEqualTo(InteractionStatus.ESCALATED);
    }

    @Test
    @DisplayName("A closed interaction cannot be reopened or commented on")
    void closedIsFinal() {
        interactionIn(InteractionStatus.CLOSED);
        assertThatThrownBy(() -> service.changeStatus(5L, form(InteractionStatus.OPEN, null, null)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.addComment(5L, "late note")).isInstanceOf(BusinessRuleException.class);
        verify(comments, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Moving to the same status is refused")
    void sameStatusRefused() {
        interactionIn(InteractionStatus.OPEN);
        assertThatThrownBy(() -> service.changeStatus(5L, form(InteractionStatus.OPEN, null, null)))
                .isInstanceOf(BusinessRuleException.class);
    }
}
