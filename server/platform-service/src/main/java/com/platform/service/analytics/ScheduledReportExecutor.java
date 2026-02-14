package com.platform.service.analytics;

import com.platform.common.context.TenantContext;
import com.platform.model.dto.analytics.ReportResponse;
import com.platform.model.entity.MetaReport;
import com.platform.repository.meta.MetaReportRepository;
import com.platform.service.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ScheduledReportExecutor {

    private final MetaReportRepository reportRepository;
    private final ReportPdfExportService pdfExportService;
    private final ReportExcelExportService excelExportService;
    private final NotificationService notificationService;

    /**
     * Run every hour to check for scheduled reports.
     */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void executeScheduledReports() {
        List<MetaReport> allReports = reportRepository.findAll();

        for (MetaReport report : allReports) {
            if (!"ACTIVE".equals(report.getStatus())) continue;
            if (!"true".equalsIgnoreCase(report.getScheduleEnabled())) continue;

            try {
                if (shouldRunNow(report.getScheduleCron())) {
                    executeAndDeliver(report);
                }
            } catch (Exception e) {
                log.error("Scheduled report {} failed: {}", report.getId(), e.getMessage(), e);
            }
        }
    }

    private void executeAndDeliver(MetaReport report) {
        log.info("Executing scheduled report: id={}, name={}", report.getId(), report.getName());

        // Set tenant context for the report execution
        TenantContext.setTenantId(report.getTenantId());
        TenantContext.setSystemExecution(true);

        try {
            String format = report.getScheduleFormat() != null ? report.getScheduleFormat() : "PDF";
            byte[] exportData;

            switch (format.toUpperCase()) {
                case "EXCEL" -> exportData = excelExportService.exportToExcel(report.getId());
                case "PDF" -> exportData = pdfExportService.exportToPdf(report.getId());
                default -> exportData = pdfExportService.exportToPdf(report.getId());
            }

            // Send to recipients
            String recipients = report.getScheduleRecipients();
            if (recipients != null && !recipients.isBlank()) {
                for (String email : recipients.split(",")) {
                    email = email.trim();
                    if (!email.isBlank()) {
                        notificationService.sendEmail(email,
                                "Scheduled Report: " + report.getName(),
                                "Your scheduled report '" + report.getName() + "' is ready. " +
                                        "Export format: " + format + ", Size: " + exportData.length + " bytes.");
                    }
                }
            }

            // Update last executed timestamp
            report.setLastExecutedAt(Instant.now().toString());
            reportRepository.save(report);

            log.info("Scheduled report {} delivered to {} recipients",
                    report.getId(), recipients != null ? recipients.split(",").length : 0);
        } finally {
            TenantContext.clear();
        }
    }

    /**
     * Simple cron check: supports "H" (hourly), "D" (daily at midnight), or hour-based "H:8" (at 8am).
     * For full cron support, use Spring's CronExpression parser.
     */
    private boolean shouldRunNow(String cronExpr) {
        if (cronExpr == null || cronExpr.isBlank()) return false;

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        int currentHour = now.getHour();

        // Simple patterns
        if ("H".equalsIgnoreCase(cronExpr) || "HOURLY".equalsIgnoreCase(cronExpr)) {
            return true; // runs every hour
        }
        if ("D".equalsIgnoreCase(cronExpr) || "DAILY".equalsIgnoreCase(cronExpr)) {
            return currentHour == 0; // runs at midnight UTC
        }

        // Hour-based: "H:8" means run at 8am UTC
        if (cronExpr.toUpperCase().startsWith("H:")) {
            try {
                int targetHour = Integer.parseInt(cronExpr.substring(2));
                return currentHour == targetHour;
            } catch (NumberFormatException e) {
                return false;
            }
        }

        // Standard cron (6-part): try Spring CronExpression
        try {
            org.springframework.scheduling.support.CronExpression cron =
                    org.springframework.scheduling.support.CronExpression.parse(cronExpr);
            // Check if it would have fired in the last hour
            LocalDateTime lastHour = now.minusHours(1);
            LocalDateTime next = cron.next(lastHour);
            return next != null && !next.isAfter(now);
        } catch (Exception e) {
            log.warn("Invalid cron expression for scheduled report: {}", cronExpr);
            return false;
        }
    }
}
