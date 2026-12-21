package com.insurance.application.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.insurance.application.dto.CustomerSearchForm;
import com.insurance.application.dto.EligibilityForm;
import com.insurance.application.enums.ServiceType;
import com.insurance.application.service.CustomerService;
import com.insurance.application.service.EligibilityService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/eligibility")
public class EligibilityController {

    private final EligibilityService eligibilityService;
    private final CustomerService customerService;

    public EligibilityController(EligibilityService eligibilityService, CustomerService customerService) {
        this.eligibilityService = eligibilityService;
        this.customerService = customerService;
    }

    @GetMapping
    public String page(@RequestParam(required = false) Long customerId,
                       @RequestParam(required = false) String term, Model model) {
        model.addAttribute("activePage", "eligibility");
        model.addAttribute("services", ServiceType.values());
        if (customerId == null) {
            CustomerPicker.populate(model, customerService, term);
            return "eligibility/check";
        }
        EligibilityForm form = new EligibilityForm();
        form.setCustomerId(customerId);
        model.addAttribute("eligibilityForm", form);
        model.addAttribute("customer", customerService.getDetail(customerId));
        return "eligibility/check";
    }

    @PostMapping("/check")
    public String check(@Valid @ModelAttribute("eligibilityForm") EligibilityForm form, BindingResult result, Model model) {
        model.addAttribute("activePage", "eligibility");
        model.addAttribute("services", ServiceType.values());
        model.addAttribute("customer", customerService.getDetail(form.getCustomerId()));
        if (!result.hasErrors()) {
            model.addAttribute("outcome", eligibilityService.check(form));
        }
        return "eligibility/check";
    }

    /** Small shared helper kept next to its users. */
    static final class CustomerPicker {
        private CustomerPicker() { }

        static void populate(Model model, CustomerService service, String term) {
            model.addAttribute("pickTerm", term == null ? "" : term);
            if (term != null && !term.isBlank()) {
                CustomerSearchForm form = new CustomerSearchForm();
                form.setField("ANY");
                form.setTerm(term);
                model.addAttribute("pickResults", service.search(form));
            }
        }
    }
}
