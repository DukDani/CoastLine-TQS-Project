package pt.ua.coastline.maintenance;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pt.ua.coastline.identity.Role;

@RestController
@RequestMapping("/api/maintenance")
@RequiredArgsConstructor
public class MaintenanceTicketController {

    private final MaintenanceTicketService service;

    @GetMapping("/tickets")
    public List<MaintenanceTicketDto> listTickets(@AuthenticationPrincipal Jwt token) {
        Role role = Role.valueOf(token.getClaimAsStringList("roles").getFirst());
        return service.listTickets(token.getSubject(), role);
    }

    @GetMapping("/technicians")
    public List<MaintenanceTechnicianDto> listTechnicians() {
        return service.listTechnicians();
    }

    @PostMapping("/tickets")
    @ResponseStatus(HttpStatus.CREATED)
    public MaintenanceTicketDto openTicket(
            @AuthenticationPrincipal Jwt token,
            @Valid @RequestBody MaintenanceTicketRequest request) {
        return service.openTicket(token.getSubject(), request);
    }

    @PatchMapping("/tickets/{ticketId}/complete")
    public MaintenanceTicketDto completeTicket(
            @PathVariable long ticketId, @AuthenticationPrincipal Jwt token) {
        Role role = Role.valueOf(token.getClaimAsStringList("roles").getFirst());
        return service.completeTicket(ticketId, token.getSubject(), role);
    }
}
