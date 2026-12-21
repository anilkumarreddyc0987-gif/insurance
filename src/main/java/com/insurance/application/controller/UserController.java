package com.insurance.application.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.insurance.application.dto.PasswordResetForm;
import com.insurance.application.dto.UserForm;
import com.insurance.application.service.UserService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String list(Model model) {
        return view(model, new UserForm());
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("userForm") UserForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("openCreate", true);
            return view(model, form);
        }
        userService.create(form);
        redirect.addFlashAttribute("successMessage", "User created.");
        return "redirect:/users";
    }

    @PostMapping("/{id}/enabled")
    public String setEnabled(@PathVariable Long id, @RequestParam boolean enabled, RedirectAttributes redirect) {
        userService.setEnabled(id, enabled);
        redirect.addFlashAttribute("successMessage", enabled ? "User enabled." : "User disabled.");
        return "redirect:/users";
    }

    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable Long id, @RequestParam String role, RedirectAttributes redirect) {
        userService.changeRole(id, role);
        redirect.addFlashAttribute("successMessage", "Role updated.");
        return "redirect:/users";
    }

    @PostMapping("/{id}/password")
    public String resetPassword(@PathVariable Long id, @Valid @ModelAttribute PasswordResetForm form,
                                BindingResult result, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("errorMessage", "Password must be 10 to 72 characters.");
        } else {
            userService.resetPassword(id, form);
            redirect.addFlashAttribute("successMessage", "Password reset.");
        }
        return "redirect:/users";
    }

    private String view(Model model, UserForm form) {
        model.addAttribute("activePage", "users");
        model.addAttribute("users", userService.listAll());
        model.addAttribute("userForm", form);
        model.addAttribute("roles", new String[] {"AGENT", "SUPERVISOR", "ADMIN"});
        return "users/list";
    }
}
