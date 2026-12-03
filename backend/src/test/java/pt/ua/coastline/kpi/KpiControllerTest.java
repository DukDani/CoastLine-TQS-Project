package pt.ua.coastline.kpi;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pt.ua.coastline.identity.Role;

/** US8.1 through the real security rules: only municipality managers and admins read the KPI report. */
@WebMvcTest(KpiController.class)
class KpiControllerTest {

    private static final LocalDate FROM = LocalDate.parse("2026-06-15");
    private static final LocalDate TO = LocalDate.parse("2026-09-15");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private KpiService service;

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"MUNICIPALITY_MANAGER", "ADMIN"})
    void managersAndAdminsGetTheReportForTheRequestedPeriodAndSeason(Role role) throws Exception {
        when(service.report(FROM, TO, KpiSeason.HIGH)).thenReturn(
                new KpiReportDto(FROM, TO, KpiSeason.HIGH, 20.0, 80.0, 97, 1.0, 2.5, true, null, null));

        mvc.perform(get("/api/kpis").param("from", "2026-06-15").param("to", "2026-09-15").param("season", "HIGH")
                        .with(tokenFor(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.season").value("HIGH"))
                .andExpect(jsonPath("$.utilizationPercent").value(20.0))
                .andExpect(jsonPath("$.availabilityPercent").value(80.0))
                .andExpect(jsonPath("$.availabilityTargetPercent").value(97));
    }

    @Test
    void usesTheCustomSeasonWhenNoSeasonIsGiven() throws Exception {
        when(service.report(FROM, FROM, KpiSeason.CUSTOM)).thenReturn(
                new KpiReportDto(FROM, FROM, KpiSeason.CUSTOM, null, null, 97, null, null, false, null, null));

        mvc.perform(get("/api/kpis").param("from", "2026-06-15").param("to", "2026-06-15")
                        .with(tokenFor(Role.MUNICIPALITY_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.season").value("CUSTOM"));

        verify(service).report(FROM, FROM, KpiSeason.CUSTOM);
    }

    @Test
    void withoutATokenIsUnauthorized() throws Exception {
        mvc.perform(get("/api/kpis").param("from", "2026-06-15").param("to", "2026-09-15"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"TOURIST", "OPERATOR", "TECHNICIAN"})
    void otherRolesAreForbidden(Role role) throws Exception {
        mvc.perform(get("/api/kpis").param("from", "2026-06-15").param("to", "2026-09-15").with(tokenFor(role)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void anInvalidPeriodIsABadRequest() throws Exception {
        when(service.report(TO, FROM, KpiSeason.CUSTOM))
                .thenThrow(new IllegalArgumentException("The period start must be on or before its end"));

        mvc.perform(get("/api/kpis").param("from", "2026-09-15").param("to", "2026-06-15")
                        .with(tokenFor(Role.MUNICIPALITY_MANAGER)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The period start must be on or before its end"));
    }

    @Test
    void aMissingDateIsABadRequest() throws Exception {
        mvc.perform(get("/api/kpis").param("from", "2026-06-15").with(tokenFor(Role.MUNICIPALITY_MANAGER)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    /** A bearer token carrying one role, as {@code SecurityConfig} turns the "roles" claim into authorities. */
    private static RequestPostProcessor tokenFor(Role role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
