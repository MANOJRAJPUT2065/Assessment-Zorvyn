package com.zorvyn.finance.controller;

import com.zorvyn.finance.domain.RecordType;
import com.zorvyn.finance.domain.Role;
import com.zorvyn.finance.dto.FinancialRecordRequest;
import com.zorvyn.finance.dto.FinancialRecordResponse;
import com.zorvyn.finance.dto.FinancialRecordUpdateRequest;
import com.zorvyn.finance.security.CurrentUser;
import com.zorvyn.finance.security.RequestUser;
import com.zorvyn.finance.service.AuthorizationService;
import com.zorvyn.finance.service.FinancialRecordService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/records")
/**
 * Operational endpoints for finance records.
 * Read access is broad, while write access is intentionally restricted to admins.
 */
public class FinancialRecordController {

    private final FinancialRecordService financialRecordService;
    private final AuthorizationService authorizationService;

    public FinancialRecordController(
            FinancialRecordService financialRecordService,
            AuthorizationService authorizationService
    ) {
        this.financialRecordService = financialRecordService;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    public List<FinancialRecordResponse> getRecords(
            @CurrentUser RequestUser user,
            @RequestParam(required = false) RecordType type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(defaultValue = "0") int offset
    ) {
        authorizationService.requireAnyRole(user, Role.VIEWER, Role.ANALYST, Role.ADMIN);
        return financialRecordService.getRecords(type, category, startDate, endDate, limit, offset);
    }

    @GetMapping("/{recordId}")
    public FinancialRecordResponse getRecord(@CurrentUser RequestUser user, @PathVariable Long recordId) {
        authorizationService.requireAnyRole(user, Role.VIEWER, Role.ANALYST, Role.ADMIN);
        return financialRecordService.getRecord(recordId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FinancialRecordResponse createRecord(
            @CurrentUser RequestUser user,
            @Valid @RequestBody FinancialRecordRequest request
    ) {
        authorizationService.requireAnyRole(user, Role.ADMIN);
        return financialRecordService.createRecord(request, user);
    }

    @PatchMapping("/{recordId}")
    public FinancialRecordResponse updateRecord(
            @CurrentUser RequestUser user,
            @PathVariable Long recordId,
            @Valid @RequestBody FinancialRecordUpdateRequest request
    ) {
        authorizationService.requireAnyRole(user, Role.ADMIN);
        return financialRecordService.updateRecord(recordId, request);
    }

    @DeleteMapping("/{recordId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRecord(@CurrentUser RequestUser user, @PathVariable Long recordId) {
        authorizationService.requireAnyRole(user, Role.ADMIN);
        financialRecordService.deleteRecord(recordId);
    }
}
