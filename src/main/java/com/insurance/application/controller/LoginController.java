package com.insurance.application.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    /** Renders templates/login.html. Authentication itself is handled by Spring Security's filter chain. */
    @GetMapping("/login")
    public String login() {
        return "login";
    }
}
