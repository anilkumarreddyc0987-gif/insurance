package com.insurance.application.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.insurance.application.dto.Views.DashboardStats;
import com.insurance.application.service.DashboardService;

/** JSON endpoint used by the dashboard's "Refresh" button (AJAX). */
@RestController
public class DashboardApiController {

    private final DashboardService dashboardService;

    public DashboardApiController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/api/dashboard/stats")
    public DashboardStats stats() {
        return dashboardService.loadStats();
    }
}
