package pt.ua.coastline.season;

import static pt.ua.coastline.common.OpenApiConfig.TAG_SEASONAL_RULES;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** US4.1: the season calendar, for municipality managers and admins. */
@RestController
@RequestMapping("/api/seasons/periods")
@RequiredArgsConstructor
@Tag(name = TAG_SEASONAL_RULES)
@SecurityRequirement(name = "bearerAuth")
public class SeasonPeriodController {

    private static final String WHO = "MUNICIPALITY_MANAGER or ADMIN (US4.1). ";
    private static final String NO_TOKEN = "No token, or an invalid or expired one";
    private static final String WRONG_ROLE = "The caller is not a MUNICIPALITY_MANAGER or ADMIN";
    private static final String OVERLAP = "The period shares a day with another period (BR8)";

    private final SeasonPeriodService service;

    @GetMapping
    @Operation(summary = "List the season calendar",
            description = WHO + "Every period, earliest first. A date outside every period is LOW season (BR8).")
    @ApiResponse(responseCode = "200", description = "The periods of the calendar")
    @ApiResponse(responseCode = "401", description = NO_TOKEN)
    @ApiResponse(responseCode = "403", description = WRONG_ROLE)
    public List<SeasonPeriodDto> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a season period",
            description = WHO + "Both days are included. Periods cannot overlap, so every date belongs to exactly "
                    + "one season (BR8); prices and zone caps follow it.")
    @ApiResponse(responseCode = "201", description = "Period added")
    @ApiResponse(responseCode = "400", description = "Missing field, or the last day is before the first")
    @ApiResponse(responseCode = "401", description = NO_TOKEN)
    @ApiResponse(responseCode = "403", description = WRONG_ROLE)
    @ApiResponse(responseCode = "409", description = OVERLAP)
    public SeasonPeriodDto create(@Valid @RequestBody SeasonPeriodRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Change a season period",
            description = WHO + "Replaces its season, dates and name. The new dates may not overlap any other "
                    + "period (BR8).")
    @ApiResponse(responseCode = "200", description = "Period changed")
    @ApiResponse(responseCode = "400", description = "Missing field, or the last day is before the first")
    @ApiResponse(responseCode = "401", description = NO_TOKEN)
    @ApiResponse(responseCode = "403", description = WRONG_ROLE)
    @ApiResponse(responseCode = "404", description = "No period with this id")
    @ApiResponse(responseCode = "409", description = OVERLAP)
    public SeasonPeriodDto update(@Parameter(description = "Period id", example = "1") @PathVariable long id,
            @Valid @RequestBody SeasonPeriodRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a season period",
            description = WHO + "Its days become LOW season (BR8).")
    @ApiResponse(responseCode = "204", description = "Period removed")
    @ApiResponse(responseCode = "401", description = NO_TOKEN)
    @ApiResponse(responseCode = "403", description = WRONG_ROLE)
    @ApiResponse(responseCode = "404", description = "No period with this id")
    public void delete(@Parameter(description = "Period id", example = "1") @PathVariable long id) {
        service.delete(id);
    }
}
