package com.insurance.application.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.insurance.application.dto.CustomerForm;
import com.insurance.application.dto.CustomerSearchForm;
import com.insurance.application.dto.IssuePolicyForm;
import com.insurance.application.enums.InsuranceCategory;
import com.insurance.application.service.ProductService;
import com.insurance.application.enums.PaymentStatus;
import com.insurance.application.exception.BusinessRuleException;
import com.insurance.application.service.PolicyService;
import com.insurance.application.dto.VehicleForm;
import com.insurance.application.service.AuditService;
import com.insurance.application.service.CustomerService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/workspace")
public class WorkspaceController {

    private final CustomerService customerService;
    private final AuditService audit;
    private final PolicyService policyService;
    private final ProductService productService;

    public WorkspaceController(CustomerService customerService, AuditService audit, PolicyService policyService,
                               ProductService productService) {
        this.productService = productService;
        this.customerService = customerService;
        this.audit = audit;
        this.policyService = policyService;
    }

    /** Search uses GET so results can be refreshed; only the search term appears in the URL, never customer data. */
    @GetMapping
    public String search(@Valid @ModelAttribute("searchForm") CustomerSearchForm form, BindingResult result, Model model) {
        model.addAttribute("activePage", "workspace");
        if (!result.hasErrors() && form.getTerm() != null && !form.getTerm().isBlank()) {
            model.addAttribute("results", customerService.search(form));
            model.addAttribute("searched", true);
            audit.log("CUSTOMER_SEARCHED", "Customer", null, "field " + form.getField());
        }
        return "workspace/search";
    }

    @GetMapping("/customers/{id}")
    public String details(@PathVariable Long id, Model model) {
        model.addAttribute("activePage", "workspace");
        model.addAttribute("customer", customerService.getDetail(id));
        model.addAttribute("vehicleForm", new VehicleForm());
        audit.log("CUSTOMER_VIEWED", "Customer", id, null);
        return "workspace/customer";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/customers/new")
    public String newCustomer(Model model) {
        model.addAttribute("customerForm", new CustomerForm());
        return registrationView(model);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/customers")
    public String create(@Valid @ModelAttribute("customerForm") CustomerForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return registrationView(model);
        }
        Long id;
        try {
            id = customerService.create(form);
        } catch (BusinessRuleException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return registrationView(model);
        }
        redirect.addFlashAttribute("successMessage", form.getProductIds().isEmpty()
                ? "Customer registered." : "Customer registered and insurance issued.");
        return "redirect:/workspace/customers/" + id;
    }

    private String registrationView(Model model) {
        model.addAttribute("activePage", "workspace");
        model.addAttribute("editing", false);
        addCatalogue(model);
        return "workspace/customer-form";
    }

    private void addCatalogue(Model model) {
        var products = productService.listActive();
        model.addAttribute("products", products);
        java.util.Map<InsuranceCategory, java.util.List<com.insurance.application.dto.Views.ProductView>> catalogue =
                new java.util.LinkedHashMap<>();
        for (InsuranceCategory c : InsuranceCategory.values()) {
            var inType = products.stream().filter(p -> p.category() == c).toList();
            if (!inType.isEmpty()) {
                catalogue.put(c, inType);
            }
        }
        model.addAttribute("catalogue", catalogue);
        model.addAttribute("typeCount", products.stream().map(p -> p.category()).distinct().count());
        model.addAttribute("paymentStatuses", PaymentStatus.values());
    }

    @GetMapping("/customers/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        model.addAttribute("activePage", "workspace");
        model.addAttribute("customerForm", customerService.getForm(id));
        model.addAttribute("customerId", id);
        model.addAttribute("editing", true);
        return "workspace/customer-form";
    }

    @PostMapping("/customers/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("customerForm") CustomerForm form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("activePage", "workspace");
            model.addAttribute("customerId", id);
            model.addAttribute("editing", true);
            return "workspace/customer-form";
        }
        customerService.update(id, form);
        redirect.addFlashAttribute("successMessage", "Customer details updated.");
        return "redirect:/workspace/customers/" + id;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/customers/{id}/vehicles")
    public String addVehicle(@PathVariable Long id, @Valid @ModelAttribute("vehicleForm") VehicleForm form,
                             BindingResult result, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("errorMessage", result.getAllErrors().get(0).getDefaultMessage());
        } else {
            customerService.addVehicle(id, form);
            redirect.addFlashAttribute("successMessage", "Vehicle added.");
        }
        return "redirect:/workspace/customers/" + id;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/customers/{id}/policies/new")
    public String newPolicy(@PathVariable Long id, Model model) {
        return policyView(id, new IssuePolicyForm(), model);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/customers/{id}/policies")
    public String issuePolicy(@PathVariable Long id, @Valid @ModelAttribute("policyForm") IssuePolicyForm form,
                              BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return policyView(id, form, model);
        }
        try {
            policyService.issue(id, form.getProductId(), form.getVehicleIds(), form.getStartDate(), form.getPaymentStatus());
        } catch (BusinessRuleException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return policyView(id, form, model);
        }
        redirect.addFlashAttribute("successMessage", "Insurance issued to the customer.");
        return "redirect:/workspace/customers/" + id;
    }

    private String policyView(Long id, IssuePolicyForm form, Model model) {
        model.addAttribute("activePage", "workspace");
        model.addAttribute("customer", customerService.getDetail(id));
        model.addAttribute("policyForm", form);
        addCatalogue(model);
        return "workspace/policy-form";
    }
}
