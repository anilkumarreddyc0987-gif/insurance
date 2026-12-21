package com.insurance.application.controller;

import java.nio.charset.StandardCharsets;

import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.insurance.application.dto.*;
import com.insurance.application.dto.Views.ClaimSummary;
import com.insurance.application.enums.ClaimStatus;
import com.insurance.application.service.ClaimService;
import com.insurance.application.service.CustomerService;
import com.insurance.application.service.UserService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/claims")
public class ClaimController {

    private static final int PAGE_SIZE = 10;

    private final ClaimService claimService;
    private final CustomerService customerService;
    private final UserService userService;

    public ClaimController(ClaimService claimService, CustomerService customerService, UserService userService) {
        this.claimService = claimService;
        this.customerService = customerService;
        this.userService = userService;
    }

    @GetMapping
    public String list(@ModelAttribute("searchForm") ClaimSearchForm form,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        Page<ClaimSummary> claims = claimService.search(form, PageRequest.of(Math.max(page, 0), PAGE_SIZE));
        model.addAttribute("activePage", "claims");
        model.addAttribute("claims", claims);
        model.addAttribute("statuses", ClaimStatus.values());
        return "claims/list";
    }

    @GetMapping("/new")
    public String newClaim(@RequestParam(required = false) Long customerId,
                           @RequestParam(required = false) String term, Model model) {
        model.addAttribute("activePage", "claims");
        if (customerId == null) {
            EligibilityController.CustomerPicker.populate(model, customerService, term);
            return "claims/form";
        }
        ClaimForm form = new ClaimForm();
        form.setCustomerId(customerId);
        return formView(model, form);
    }

    @PostMapping
    public String register(@Valid @ModelAttribute("claimForm") ClaimForm form, BindingResult result,
                           Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return formView(model, form);
        }
        Long id = claimService.register(form);
        redirect.addFlashAttribute("successMessage", "Claim registered.");
        return "redirect:/claims/" + id;
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model) {
        model.addAttribute("activePage", "claims");
        model.addAttribute("claim", claimService.getDetail(id));
        model.addAttribute("statusForm", new ClaimStatusForm());
        model.addAttribute("remarkForm", new RemarkForm());
        model.addAttribute("assignees", userService.assignees());
        return "claims/detail";
    }

    @PostMapping("/{id}/status")
    public String changeStatus(@PathVariable Long id, @Valid @ModelAttribute("statusForm") ClaimStatusForm form,
                               BindingResult result, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("errorMessage", "Choose a valid status.");
        } else {
            claimService.changeStatus(id, form);
            redirect.addFlashAttribute("successMessage", "Claim status updated to " + com.insurance.application.util.Labels.of(form.getNewStatus()).toLowerCase() + ".");
        }
        return "redirect:/claims/" + id;
    }

    @PostMapping("/{id}/remarks")
    public String addRemark(@PathVariable Long id, @Valid @ModelAttribute("remarkForm") RemarkForm form,
                            BindingResult result, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("errorMessage", "Enter a remark of up to 1000 characters.");
        } else {
            claimService.addRemark(id, form.getRemark());
            redirect.addFlashAttribute("successMessage", "Remark added.");
        }
        return "redirect:/claims/" + id;
    }

    @PostMapping("/{id}/assign")
    public String assign(@PathVariable Long id, @ModelAttribute AssignForm form, RedirectAttributes redirect) {
        claimService.assign(id, form.getAssigneeId());
        redirect.addFlashAttribute("successMessage", "Assignment updated.");
        return "redirect:/claims/" + id;
    }

    @PostMapping("/{id}/documents")
    public String upload(@PathVariable Long id, @RequestParam("file") MultipartFile file, RedirectAttributes redirect) {
        claimService.uploadDocument(id, file);
        redirect.addFlashAttribute("successMessage", "Document uploaded.");
        return "redirect:/claims/" + id;
    }

    @GetMapping("/{id}/documents/{documentId}")
    public ResponseEntity<Resource> download(@PathVariable Long id, @PathVariable Long documentId) {
        var doc = claimService.loadDocument(id, documentId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(doc.filename(), StandardCharsets.UTF_8).build().toString())
                .body(doc.resource());
    }

    private String formView(Model model, ClaimForm form) {
        model.addAttribute("activePage", "claims");
        model.addAttribute("claimForm", form);
        model.addAttribute("customer", customerService.getDetail(form.getCustomerId()));
        model.addAttribute("assignees", userService.assignees());
        model.addAttribute("serviceTypes", com.insurance.application.enums.ServiceType.values());
        return "claims/form";
    }
}
