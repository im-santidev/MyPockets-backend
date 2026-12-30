package io.github.imsantidev.mypockets.report.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import io.github.imsantidev.mypockets.report.model.CategoryReport;
import io.github.imsantidev.mypockets.report.model.CategoryReportType;
import io.github.imsantidev.mypockets.report.model.MonthlyReport;
import io.github.imsantidev.mypockets.report.model.SummaryReport;

public interface IReportQueryService {

    SummaryReport getSummary(UUID userOid, LocalDate from, LocalDate to, ZoneId userZone);
    CategoryReport getByCategory(UUID userOid, LocalDate from, LocalDate to, CategoryReportType type, ZoneId userZone);
    MonthlyReport getByMonth(UUID userOid, Integer year, ZoneId userZone);
}
