package pt.ua.coastline.identity;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

@WebMvcTest(AdminUserController.class)
class AdminUserControllerTest {

    private static final String OPERATOR_BODY = "{\"role\":\"OPERATOR\"}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private RoleAssignmentService service;

    @Test
    void anAdminListsTheAccounts() throws Exception {
        when(service.listAccounts()).thenReturn(List.of(new AccountDto("rita@example.com", Role.TOURIST)));

        mvc.perform(get("/api/admin/users").with(tokenFor(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("rita@example.com"))
                .andExpect(jsonPath("$[0].role").value("TOURIST"));
    }

    @Test
    void anAdminAssignsARole() throws Exception {
        when(service.assignRole("rita@example.com", Role.OPERATOR))
                .thenReturn(new AccountDto("rita@example.com", Role.OPERATOR));

        mvc.perform(put("/api/admin/users/rita@example.com/role").with(tokenFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(OPERATOR_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("rita@example.com"))
                .andExpect(jsonPath("$.role").value("OPERATOR"));
    }

    @Test
    void withoutATokenTheRequestNeedsAuthentication() throws Exception {
        mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/admin/users/rita@example.com/role")
                        .contentType(MediaType.APPLICATION_JSON).content(OPERATOR_BODY))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = "ADMIN", mode = EnumSource.Mode.EXCLUDE)
    void anyOtherRoleIsForbidden(Role role) throws Exception {
        mvc.perform(get("/api/admin/users").with(tokenFor(role))).andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/users/rita@example.com/role").with(tokenFor(role))
                        .contentType(MediaType.APPLICATION_JSON).content(OPERATOR_BODY))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void theAdminRoleIsABadRequest() throws Exception {
        when(service.assignRole("rita@example.com", Role.ADMIN)).thenThrow(new RoleNotAssignableException(Role.ADMIN));

        mvc.perform(put("/api/admin/users/rita@example.com/role").with(tokenFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The role ADMIN cannot be assigned"));
    }

    @Test
    void aMissingOrUnknownRoleIsABadRequest() throws Exception {
        mvc.perform(put("/api/admin/users/rita@example.com/role").with(tokenFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/admin/users/rita@example.com/role").with(tokenFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"PILOT\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void anUnknownAccountIsNotFound() throws Exception {
        when(service.assignRole("ninguem@example.com", Role.OPERATOR))
                .thenThrow(new AccountNotFoundException("ninguem@example.com"));

        mvc.perform(put("/api/admin/users/ninguem@example.com/role").with(tokenFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(OPERATOR_BODY))
                .andExpect(status().isNotFound());
    }

    @Test
    void anAdminAccountIsAConflict() throws Exception {
        when(service.assignRole("admin@example.com", Role.OPERATOR)).thenThrow(new AdminRoleLockedException());

        mvc.perform(put("/api/admin/users/admin@example.com/role").with(tokenFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(OPERATOR_BODY))
                .andExpect(status().isConflict());
    }

    private static RequestPostProcessor tokenFor(Role role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
