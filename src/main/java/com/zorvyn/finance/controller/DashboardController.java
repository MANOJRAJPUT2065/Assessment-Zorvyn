package com.zorvyn.finance.controller;

import com.zorvyn.finance.domain.Role;
import com.zorvyn.finance.dto.DashboardSummaryResponse;
import com.zorvyn.finance.security.CurrentUser;
import com.zorvyn.finance.security.RequestUser;
import com.zorvyn.finance.service.AuthorizationService;
import com.zorvyn.finance.service.DashboardService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard")
/**
 * Read-only analytics endpoints for the finance dashboard.
 */
public class DashboardController {

    private final DashboardService dashboardService;
    private final AuthorizationService authorizationService;

    public DashboardController(DashboardService dashboardService, AuthorizationService authorizationService) {
        this.dashboardService = dashboardService;
        this.authorizationService = authorizationService;
    }

    @GetMapping("/summary")
    public DashboardSummaryResponse getSummary(
            @CurrentUser RequestUser user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        authorizationService.requireAnyRole(user, Role.ANALYST, Role.ADMIN);
        return dashboardService.getSummary(startDate, endDate);
    }
}
