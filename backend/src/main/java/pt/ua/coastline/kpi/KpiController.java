package pt.ua.coastline.kpi;

import static pt.ua.coastline.common.OpenApiConfig.TAG_KPIS;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/kpis")
@RequiredArgsConstructor
@Tag(name = TAG_KPIS)
public class KpiController {

    private final KpiService service;

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping
    @Operation(summary = "Business KPIs for a period",
            description = "MUNICIPALITY_MANAGER or ADMIN (US8.1). Utilization, availability against its target, "
                    + "trips per day and average repair time between two dates, both included (UTC days). "
                    + "The period may be at most 366 days. Only the time up to now and since the status history "
                    + "began is measured; `historyComplete` says whether that covers the whole period.")
    @ApiResponse(responseCode = "200", description = "The KPI report")
    @ApiResponse(responseCode = "400", description = "Missing or invalid dates, start after end, or more than 366 days")
    @ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
    @ApiResponse(responseCode = "403", description = "The caller is not a MUNICIPALITY_MANAGER or ADMIN")
    public KpiReportDto report(
            @Parameter(description = "First day of the period (ISO date)", example = "2026-07-01")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Last day of the period, included (ISO date)", example = "2026-07-31")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "Label for the period, returned as given so reports can be compared by season")
            @RequestParam(defaultValue = "CUSTOM") KpiSeason season) {
        return service.report(from, to, season);
    }
}
