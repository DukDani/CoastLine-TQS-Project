package pt.ua.coastline.dashboard;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pt.ua.coastline.identity.Role;

@WebMvcTest(DashboardController.class)
class DashboardControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TouristDashboardService service;

    @Test
    void aTouristGetsTheirOwnDashboard() throws Exception {
        Instant at = Instant.parse("2026-07-10T15:00:00Z");
        when(service.dashboardOf("eva.painel@example.com")).thenReturn(new TouristDashboardDto(
                null,
                List.of(new DashboardTripDto(1L, "DB-001", at, at.plusSeconds(7800), 130, 10, 200)),
                null,
                List.of(),
                List.of(new ChargeDto(ChargeType.OVERTIME, "10 min overtime on DB-001", 200, at, ChargeStatus.CHARGED)),
                200));

        mvc.perform(get("/api/dashboard").with(jwt().jwt(token -> token.subject("eva.painel@example.com"))
                        .authorities(new SimpleGrantedAuthority("ROLE_" + Role.TOURIST.name()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pastTrips[0].costCents").value(200))
                .andExpect(jsonPath("$.charges[0].type").value("OVERTIME"))
                .andExpect(jsonPath("$.totalChargedCents").value(200));
    }
}
