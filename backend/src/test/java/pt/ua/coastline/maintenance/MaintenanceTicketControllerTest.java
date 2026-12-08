package pt.ua.coastline.maintenance;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.vehicle.VehicleNotFoundException;

@WebMvcTest(MaintenanceTicketController.class)
class MaintenanceTicketControllerTest {

    private static final String OPERATOR = "operator@example.com";
    private static final String TECHNICIAN = "tech@example.com";
    private static final String REQUEST = "{\"vehicleCode\":\"ES-001\",\"technicianEmail\":\"tech@example.com\",\"description\":\"Brake repair\"}";

    @Autowired private MockMvc mvc;
    @MockitoBean private MaintenanceTicketService service;

    @Test
    void operatorCanOpenTickets() throws Exception {
        when(service.openTicket(org.mockito.ArgumentMatchers.eq(OPERATOR), any(MaintenanceTicketRequest.class)))
                .thenReturn(ticket());

        mvc.perform(post("/api/maintenance/tickets").with(auth(OPERATOR, Role.OPERATOR))
                        .contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.slaHours").value(4));
    }

    @Test
    void touristCannotCreateMaintenanceTickets() throws Exception {
        mvc.perform(post("/api/maintenance/tickets").with(auth("tourist@example.com", Role.TOURIST))
                        .contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void onlyOperatorAndAdminCanReadTechnicianDirectory() throws Exception {
        mvc.perform(get("/api/maintenance/technicians").with(auth(TECHNICIAN, Role.TECHNICIAN)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void operatorCanReadTechnicianDirectory() throws Exception {
        when(service.listTechnicians()).thenReturn(List.of(new MaintenanceTechnicianDto(TECHNICIAN)));

        mvc.perform(get("/api/maintenance/technicians").with(auth(OPERATOR, Role.OPERATOR)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].email").value(TECHNICIAN));
    }

    @Test
    void technicianCanListAndCompleteTheirTickets() throws Exception {
        when(service.listTicketsForTechnician(TECHNICIAN)).thenReturn(List.of(ticket()));
        when(service.completeTicket(7L, TECHNICIAN)).thenReturn(closedTicket());

        mvc.perform(get("/api/maintenance/tickets").with(auth(TECHNICIAN, Role.TECHNICIAN)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].deadlineAt").exists());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/maintenance/tickets/7/complete").with(auth(TECHNICIAN, Role.TECHNICIAN)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.slaBreached").value(true));
    }

    @Test
    void operatorCannotReadOrCompleteTechnicianTickets() throws Exception {
        mvc.perform(get("/api/maintenance/tickets").with(auth(OPERATOR, Role.OPERATOR)))
                .andExpect(status().isForbidden());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/maintenance/tickets/7/complete").with(auth(OPERATOR, Role.OPERATOR)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void technicianTicketErrorsAreTranslatedToHttpResponses() throws Exception {
        when(service.completeTicket(7L, TECHNICIAN)).thenThrow(
                new MaintenanceTicketNotFoundException(7L),
                new MaintenanceTicketNotAssignedException(7L),
                new MaintenanceTicketAlreadyClosedException(7L));

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/maintenance/tickets/7/complete").with(auth(TECHNICIAN, Role.TECHNICIAN)))
                .andExpect(status().isNotFound());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/maintenance/tickets/7/complete").with(auth(TECHNICIAN, Role.TECHNICIAN)))
                .andExpect(status().isForbidden());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/maintenance/tickets/7/complete").with(auth(TECHNICIAN, Role.TECHNICIAN)))
                .andExpect(status().isConflict());
    }

    @Test
    void maintenanceErrorsAreTranslatedToHttpResponses() throws Exception {
        when(service.openTicket(org.mockito.ArgumentMatchers.eq(OPERATOR), any(MaintenanceTicketRequest.class)))
                .thenThrow(new VehicleNotFoundException("ES-001"),
                        new MaintenanceTechnicianNotFoundException(TECHNICIAN),
                        new InvalidMaintenanceVehicleStateException(
                                "ES-001", pt.ua.coastline.vehicle.VehicleStatus.IN_USE));
        mvc.perform(post("/api/maintenance/tickets").with(auth(OPERATOR, Role.OPERATOR))
                        .contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/maintenance/tickets").with(auth(OPERATOR, Role.OPERATOR))
                        .contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/maintenance/tickets").with(auth(OPERATOR, Role.OPERATOR))
                        .contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isConflict());
    }

    private static RequestPostProcessor auth(String email, Role role) {
        return jwt().jwt(token -> token.subject(email).claim("roles", List.of(role.name())))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    private static MaintenanceTicketDto ticket() {
        Instant opened = Instant.parse("2026-07-01T10:00:00Z");
        return new MaintenanceTicketDto(7L, "ES-001", "Brake repair", OPERATOR, TECHNICIAN,
                MaintenanceSlaSeason.HIGH, 4, opened, opened.plusSeconds(4 * 3600L),
                MaintenanceTicketStatus.OPEN, null, false);
    }

    private static MaintenanceTicketDto closedTicket() {
        Instant opened = Instant.parse("2026-07-01T10:00:00Z");
        return new MaintenanceTicketDto(7L, "ES-001", "Brake repair", OPERATOR, TECHNICIAN,
                MaintenanceSlaSeason.HIGH, 4, opened, opened.plusSeconds(4 * 3600L),
                MaintenanceTicketStatus.CLOSED, opened.plusSeconds(5 * 3600L), true);
    }
}
