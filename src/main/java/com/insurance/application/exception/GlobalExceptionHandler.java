package com.insurance.application.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Central exception handling. Messages shown to users are deliberately generic for unexpected errors;
 * details go to the log (which must never contain customer data).
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static boolean wantsJson(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/api/")
                || "XMLHttpRequest".equals(request.getHeader("X-Requested-With"));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Object notFound(ResourceNotFoundException ex, HttpServletRequest request, Model model) {
        if (wantsJson(request)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(ex.getMessage()));
        }
        model.addAttribute("status", 404);
        model.addAttribute("title", "Not found");
        model.addAttribute("message", ex.getMessage());
        return "error/error";
    }

    @ExceptionHandler(BusinessRuleException.class)
    public Object businessRule(BusinessRuleException ex, HttpServletRequest request, RedirectAttributes redirect) {
        if (wantsJson(request)) {
            return ResponseEntity.badRequest().body(new ApiError(ex.getMessage()));
        }
        redirect.addFlashAttribute("errorMessage", ex.getMessage());
        return "redirect:" + returnPath(request);
    }

    /**
     * Where to send the user after a rejected action. Derived from the request path (not the Referer header,
     * which browsers may omit or an attacker may forge): /claims/7/status goes back to /claims/7.
     */
    static String returnPath(HttpServletRequest request) {
        String[] parts = request.getRequestURI().replaceFirst("^/", "").split("/");
        if (parts.length >= 3 && parts[1].matches("\\d+")) {
            return "/" + parts[0] + "/" + parts[1];
        }
        if (parts.length >= 2 && "new".equals(parts[1])) {
            return "/" + parts[0] + "/new";
        }
        return parts[0].isEmpty() ? "/dashboard" : "/" + parts[0];
    }

    @ExceptionHandler(org.springframework.orm.ObjectOptimisticLockingFailureException.class)
    public Object conflict(org.springframework.orm.ObjectOptimisticLockingFailureException ex,
                           HttpServletRequest request, RedirectAttributes redirect) {
        String message = "Someone else changed this record while you were working. Their change is shown below; please review it and try again.";
        if (wantsJson(request)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(message));
        }
        redirect.addFlashAttribute("errorMessage", message);
        return "redirect:" + returnPath(request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public void accessDenied(AccessDeniedException ex) {
        throw ex; // let Spring Security produce the 403 response
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Object tooLarge(MaxUploadSizeExceededException ex, HttpServletRequest request, RedirectAttributes redirect) {
        redirect.addFlashAttribute("errorMessage", "The file is too large. The limit is 5 MB.");
        return "redirect:" + returnPath(request);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Object unexpected(Exception ex, HttpServletRequest request, Model model) {
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        if (wantsJson(request)) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiError("Something went wrong. Please try again."));
        }
        model.addAttribute("status", 500);
        model.addAttribute("title", "Something went wrong");
        model.addAttribute("message", "An unexpected error occurred. Please try again or contact support.");
        return "error/error";
    }

    public record ApiError(String message) { }
}
