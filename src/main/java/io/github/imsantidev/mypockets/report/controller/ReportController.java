package io.github.imsantidev.mypockets.report.controller;

import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.imsantidev.mypockets.core.config.CurrentUser;
import io.github.imsantidev.mypockets.core.config.UserTimeZone;
import io.github.imsantidev.mypockets.report.dto.CategoryReportDto;
import io.github.imsantidev.mypockets.report.dto.MonthlyReportDto;
import io.github.imsantidev.mypockets.report.dto.SummaryReportDto;
import io.github.imsantidev.mypockets.report.model.CategoryReportType;
import io.github.imsantidev.mypockets.report.service.IReportQueryService;
import lombok.RequiredArgsConstructor;

/**
 * Shows the reports of the current user, with the totals of each currency apart. Without dates, a
 * report covers the current month until today.
 */
@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportController {

    private final IReportQueryService reportQueryService;

    @GetMapping("/summary")
    public ResponseEntity<SummaryReportDto> getSummary(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestHeader(name = UserTimeZone.HEADER, defaultValue = UserTimeZone.DEFAULT) ZoneId userZone) {
        return ResponseEntity.ok(SummaryReportDto.fromReport(
                reportQueryService.getSummary(CurrentUser.oid(jwt), from, to, userZone)));
    }

    /**
     * Returns the expenses by category, with the refunds subtracted, or the incomes.
     */
    @GetMapping("/categories")
    public ResponseEntity<CategoryReportDto> getByCategory(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "EXPENSE") CategoryReportType type,
            @RequestHeader(name = UserTimeZone.HEADER, defaultValue = UserTimeZone.DEFAULT) ZoneId userZone) {
        return ResponseEntity.ok(CategoryReportDto.fromReport(
                reportQueryService.getByCategory(CurrentUser.oid(jwt), from, to, type, userZone)));
    }

    /**
     * Returns the twelve months of the given year, or of the current one if it is missing.
     */
    @GetMapping("/monthly")
    public ResponseEntity<MonthlyReportDto> getByMonth(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Integer year,
            @RequestHeader(name = UserTimeZone.HEADER, defaultValue = UserTimeZone.DEFAULT) ZoneId userZone) {
        return ResponseEntity.ok(MonthlyReportDto.fromReport(
                reportQueryService.getByMonth(CurrentUser.oid(jwt), year, userZone)));
    }
}
