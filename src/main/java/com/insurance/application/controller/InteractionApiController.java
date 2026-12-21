package com.insurance.application.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.insurance.application.dto.CommentForm;
import com.insurance.application.dto.Views.CommentView;
import com.insurance.application.exception.GlobalExceptionHandler.ApiError;
import com.insurance.application.service.InteractionService;

import jakarta.validation.Valid;

/** AJAX endpoint: adds a comment without reloading the page. CSRF header is added by csrfFetch(). */
@RestController
@RequestMapping("/api/interactions")
public class InteractionApiController {

    private final InteractionService interactionService;

    public InteractionApiController(InteractionService interactionService) {
        this.interactionService = interactionService;
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<?> addComment(@PathVariable Long id, @Valid @RequestBody CommentForm form,
                                        org.springframework.validation.BindingResult result) {
        if (result.hasErrors()) {
            return ResponseEntity.badRequest().body(new ApiError("Enter a comment of up to 2000 characters."));
        }
        CommentView view = interactionService.addComment(id, form.getText());
        return ResponseEntity.ok(view);
    }
}
