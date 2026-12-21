package com.insurance.application.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.insurance.application.dto.*;
import com.insurance.application.enums.InteractionCategory;
import com.insurance.application.enums.InteractionChannel;
import com.insurance.application.enums.InteractionStatus;
import com.insurance.application.service.CustomerService;
import com.insurance.application.service.InteractionService;
import com.insurance.application.service.UserService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/interactions")
public class InteractionController {

    private static final int PAGE_SIZE = 10;

    private final InteractionService interactionService;
    private final CustomerService customerService;
    private final UserService userService;

    public InteractionController(InteractionService interactionService, CustomerService customerService,
                                 UserService userService) {
        this.interactionService = interactionService;
        this.customerService = customerService;
        this.userService = userService;
    }

    @GetMapping
    public String list(@ModelAttribute("searchForm") InteractionSearchForm form,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("activePage", "interactions");
        model.addAttribute("interactions", interactionService.search(form, PageRequest.of(Math.max(page, 0), PAGE_SIZE)));
        model.addAttribute("statuses", InteractionStatus.values());
        model.addAttribute("categories", InteractionCategory.values());
        model.addAttribute("assignees", userService.assignees());
        return "interactions/list";
    }

    @GetMapping("/new")
    public String newForm(@RequestParam(required = false) Long customerId,
                          @RequestParam(required = false) String term, Model model) {
        model.addAttribute("activePage", "interactions");
        if (customerId == null) {
            EligibilityController.CustomerPicker.populate(model, customerService, term);
            return "interactions/form";
        }
        InteractionForm form = new InteractionForm();
        form.setCustomerId(customerId);
        return formView(model, form);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("interactionForm") InteractionForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return formView(model, form);
        }
        Long id = interactionService.create(form);
        redirect.addFlashAttribute("successMessage", "Interaction recorded.");
        return "redirect:/interactions/" + id;
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model) {
        model.addAttribute("activePage", "interactions");
        model.addAttribute("interaction", interactionService.getDetail(id));
        model.addAttribute("statusForm", new InteractionStatusForm());
        model.addAttribute("assignees", userService.assignees());
        return "interactions/detail";
    }

    @PostMapping("/{id}/status")
    public String changeStatus(@PathVariable Long id, @Valid @ModelAttribute("statusForm") InteractionStatusForm form,
                               BindingResult result, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("errorMessage", "Choose a valid status.");
        } else {
            interactionService.changeStatus(id, form);
            redirect.addFlashAttribute("successMessage", "Status updated.");
        }
        return "redirect:/interactions/" + id;
    }

    @PostMapping("/{id}/escalate")
    public String escalate(@PathVariable Long id, @RequestParam String reason, RedirectAttributes redirect) {
        interactionService.escalate(id, reason);
        redirect.addFlashAttribute("successMessage", "Interaction escalated.");
        return "redirect:/interactions/" + id;
    }

    @PostMapping("/{id}/assign")
    public String assign(@PathVariable Long id, @ModelAttribute AssignForm form, RedirectAttributes redirect) {
        interactionService.assign(id, form.getAssigneeId());
        redirect.addFlashAttribute("successMessage", "Assignment updated.");
        return "redirect:/interactions/" + id;
    }

    private String formView(Model model, InteractionForm form) {
        model.addAttribute("activePage", "interactions");
        model.addAttribute("interactionForm", form);
        model.addAttribute("customer", customerService.getDetail(form.getCustomerId()));
        model.addAttribute("assignees", userService.assignees());
        model.addAttribute("channels", InteractionChannel.values());
        model.addAttribute("categories", InteractionCategory.values());
        return "interactions/form";
    }
}
