package pt.ua.coastline.season;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pt.ua.coastline.identity.Role;

/** US4.1 through the real security rules: only municipality managers and admins edit the season calendar. */
@WebMvcTest(SeasonPeriodController.class)
class SeasonPeriodControllerTest {

    private static final String SUMMER = """
            {"season":"HIGH","startsOn":"2028-06-15","endsOn":"2028-09-15","name":"Summer 2028"}""";
    private static final SeasonPeriodRequest SUMMER_REQUEST = new SeasonPeriodRequest(
            Season.HIGH, LocalDate.parse("2028-06-15"), LocalDate.parse("2028-09-15"), "Summer 2028");
    private static final SeasonPeriodDto SUMMER_DTO = new SeasonPeriodDto(
            9L, Season.HIGH, LocalDate.parse("2028-06-15"), LocalDate.parse("2028-09-15"), "Summer 2028");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private SeasonPeriodService service;

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"MUNICIPALITY_MANAGER", "ADMIN"})
    void managersAndAdminsListTheCalendar(Role role) throws Exception {
        when(service.list()).thenReturn(List.of(SUMMER_DTO));

        mvc.perform(get("/api/seasons/periods").with(tokenFor(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].season").value("HIGH"))
                .andExpect(jsonPath("$[0].startsOn").value("2028-06-15"))
                .andExpect(jsonPath("$[0].endsOn").value("2028-09-15"));
    }

    @Test
    void addingAPeriodAnswersCreated() throws Exception {
        when(service.create(SUMMER_REQUEST)).thenReturn(SUMMER_DTO);

        mvc.perform(post("/api/seasons/periods").with(tokenFor(Role.MUNICIPALITY_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON).content(SUMMER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(9));
    }

    @Test
    void anOverlappingPeriodIsAConflict() throws Exception {
        when(service.create(SUMMER_REQUEST)).thenThrow(new SeasonPeriodOverlapException());

        mvc.perform(post("/api/seasons/periods").with(tokenFor(Role.MUNICIPALITY_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON).content(SUMMER))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("exactly one season")));
    }

    @Test
    void aPeriodEndingBeforeItStartsIsABadRequest() throws Exception {
        when(service.create(any())).thenThrow(
                new InvalidSeasonPeriodException("The last day of a period cannot be before its first day"));

        mvc.perform(post("/api/seasons/periods").with(tokenFor(Role.MUNICIPALITY_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"season":"HIGH","startsOn":"2028-09-15","endsOn":"2028-06-15","name":"Backwards"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The last day of a period cannot be before its first day"));
    }

    @Test
    void aMissingFieldOrAnUnknownSeasonIsABadRequest() throws Exception {
        mvc.perform(post("/api/seasons/periods").with(tokenFor(Role.MUNICIPALITY_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"season":"HIGH","startsOn":"2028-06-15","name":"No end"}"""))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/seasons/periods").with(tokenFor(Role.MUNICIPALITY_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"season":"WINTER","startsOn":"2028-06-15","endsOn":"2028-09-15","name":"X"}"""))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void changingAPeriodReturnsIt() throws Exception {
        when(service.update(9L, SUMMER_REQUEST)).thenReturn(SUMMER_DTO);

        mvc.perform(put("/api/seasons/periods/9").with(tokenFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(SUMMER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Summer 2028"));
    }

    @Test
    void changingAMissingPeriodIsNotFound() throws Exception {
        when(service.update(eq(99L), any())).thenThrow(new SeasonPeriodNotFoundException(99L));

        mvc.perform(put("/api/seasons/periods/99").with(tokenFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(SUMMER))
                .andExpect(status().isNotFound());
    }

    @Test
    void removingAPeriodAnswersNoContent() throws Exception {
        mvc.perform(delete("/api/seasons/periods/9").with(tokenFor(Role.MUNICIPALITY_MANAGER)))
                .andExpect(status().isNoContent());

        verify(service).delete(9L);
    }

    @Test
    void removingAMissingPeriodIsNotFound() throws Exception {
        doThrow(new SeasonPeriodNotFoundException(99L)).when(service).delete(99L);

        mvc.perform(delete("/api/seasons/periods/99").with(tokenFor(Role.MUNICIPALITY_MANAGER)))
                .andExpect(status().isNotFound());
    }

    @Test
    void withoutATokenIsUnauthorized() throws Exception {
        mvc.perform(get("/api/seasons/periods")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/seasons/periods").contentType(MediaType.APPLICATION_JSON).content(SUMMER))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"TOURIST", "OPERATOR", "TECHNICIAN"})
    void otherRolesAreForbidden(Role role) throws Exception {
        mvc.perform(get("/api/seasons/periods").with(tokenFor(role))).andExpect(status().isForbidden());
        mvc.perform(post("/api/seasons/periods").with(tokenFor(role))
                        .contentType(MediaType.APPLICATION_JSON).content(SUMMER))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/seasons/periods/9").with(tokenFor(role))
                        .contentType(MediaType.APPLICATION_JSON).content(SUMMER))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/seasons/periods/9").with(tokenFor(role))).andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    /** A bearer token carrying one role, as {@code SecurityConfig} turns the "roles" claim into authorities. */
    private static RequestPostProcessor tokenFor(Role role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
