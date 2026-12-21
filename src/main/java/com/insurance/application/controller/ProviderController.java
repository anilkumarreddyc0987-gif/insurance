package com.insurance.application.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.insurance.application.dto.ProviderForm;
import com.insurance.application.dto.ProviderSearchForm;
import com.insurance.application.dto.Views.ProviderView;
import com.insurance.application.enums.ProviderCategory;
import com.insurance.application.service.ProviderService;
import com.insurance.application.util.CurrentUser;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/providers")
public class ProviderController {

    private static final int PAGE_SIZE = 10;

    private final ProviderService providerService;

    public ProviderController(ProviderService providerService) {
        this.providerService = providerService;
    }

    @GetMapping
    public String search(@ModelAttribute("searchForm") ProviderSearchForm form,
                         @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("activePage", "providers");
        model.addAttribute("providers", providerService.search(form, CurrentUser.hasAnyRole("ADMIN"),
                PageRequest.of(Math.max(page, 0), PAGE_SIZE)));
        model.addAttribute("categories", ProviderCategory.values());
        return "providers/list";
    }

    @GetMapping("/new")
    @PreAuthorize("hasRole('ADMIN')")
    public String newForm(Model model) {
        return formView(model, new ProviderForm(), null);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public String create(@Valid @ModelAttribute("providerForm") ProviderForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return formView(model, form, null);
        }
        providerService.create(form);
        redirect.addFlashAttribute("successMessage", "Provider added.");
        return "redirect:/providers";
    }

    @GetMapping("/{id}/edit")
    @PreAuthorize("hasRole('ADMIN')")
    public String editForm(@PathVariable Long id, Model model) {
        ProviderView p = providerService.get(id);
        ProviderForm form = new ProviderForm();
        form.setName(p.name());
        form.setCategory(p.category());
        form.setAddressLine(p.addressLine());
        form.setCity(p.city());
        form.setPostalCode(p.postalCode());
        form.setPhone(p.phone());
        form.setEmail(p.email());
        form.setWorkingHours(p.workingHours());
        form.setInNetwork(p.inNetwork());
        return formView(model, form, id);
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("providerForm") ProviderForm form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return formView(model, form, id);
        }
        providerService.update(id, form);
        redirect.addFlashAttribute("successMessage", "Provider updated.");
        return "redirect:/providers";
    }

    @PostMapping("/{id}/active")
    @PreAuthorize("hasRole('ADMIN')")
    public String setActive(@PathVariable Long id, @RequestParam boolean active, RedirectAttributes redirect) {
        providerService.setActive(id, active);
        redirect.addFlashAttribute("successMessage", active ? "Provider activated." : "Provider deactivated.");
        return "redirect:/providers";
    }

    private String formView(Model model, ProviderForm form, Long id) {
        model.addAttribute("activePage", "providers");
        model.addAttribute("providerForm", form);
        model.addAttribute("providerId", id);
        model.addAttribute("categories", ProviderCategory.values());
        return "providers/form";
    }
}
