package pt.ua.coastline.maintenance;

import static pt.ua.coastline.common.OpenApiConfig.TAG_MAINTENANCE;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/maintenance")
@RequiredArgsConstructor
@Tag(name = TAG_MAINTENANCE)
public class MaintenanceTicketController {

    private final MaintenanceTicketService service;

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/technicians")
    @Operation(summary = "List technicians", description = "OPERATOR or ADMIN (US6.1). The technicians a ticket can be assigned to.")
    @ApiResponse(responseCode = "200", description = "Technicians, by email")
    @ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
    @ApiResponse(responseCode = "403", description = "The caller is not an OPERATOR or ADMIN")
    public List<MaintenanceTechnicianDto> listTechnicians() {
        return service.listTechnicians();
    }

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/tickets")
    @Operation(summary = "List my tickets",
            description = "TECHNICIAN (US6.2). Only the tickets assigned to the caller, earliest deadline first.")
    @ApiResponse(responseCode = "200", description = "The caller's tickets, open and closed")
    @ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
    @ApiResponse(responseCode = "403", description = "The caller is not a TECHNICIAN")
    public List<MaintenanceTicketDto> listTickets(@AuthenticationPrincipal Jwt token) {
        return service.listTicketsForTechnician(token.getSubject());
    }

    @SecurityRequirement(name = "bearerAuth")
    @PatchMapping("/tickets/{id}/complete")
    @Operation(summary = "Close a ticket",
            description = "TECHNICIAN assigned to the ticket (US6.2). Records the closing time and whether the deadline "
                    + "was missed (BR14). Closing the vehicle's last open ticket returns it to AVAILABLE (BR13); "
                    + "a RETIRED vehicle stays retired.")
    @ApiResponse(responseCode = "200", description = "The closed ticket, with `slaBreached`")
    @ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
    @ApiResponse(responseCode = "403", description = "The caller is not a TECHNICIAN, or the ticket is assigned to someone else")
    @ApiResponse(responseCode = "404", description = "No ticket has this id")
    @ApiResponse(responseCode = "409", description = "The ticket is already closed")
    public MaintenanceTicketDto completeTicket(@AuthenticationPrincipal Jwt token,
            @Parameter(description = "Id of the ticket", example = "7") @PathVariable long id) {
        return service.completeTicket(id, token.getSubject());
    }

    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/tickets")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Open a ticket",
            description = "OPERATOR or ADMIN (US6.1). Assigns a repair to a technician with a deadline of 4 h in high "
                    + "season and 24 h otherwise (BR14). An AVAILABLE vehicle moves to MAINTENANCE; a vehicle in use "
                    + "or reserved is not interrupted.")
    @ApiResponse(responseCode = "201", description = "Ticket opened, with its deadline")
    @ApiResponse(responseCode = "400", description = "Missing vehicle code, technician email or description")
    @ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
    @ApiResponse(responseCode = "403", description = "The caller is not an OPERATOR or ADMIN")
    @ApiResponse(responseCode = "404", description = "No vehicle has this code, or no technician has this email")
    @ApiResponse(responseCode = "409", description = "The vehicle is neither AVAILABLE nor already in MAINTENANCE (for example in use or reserved)")
    public MaintenanceTicketDto openTicket(
            @AuthenticationPrincipal Jwt token, @Valid @RequestBody MaintenanceTicketRequest request) {
        return service.openTicket(token.getSubject(), request);
    }
}
