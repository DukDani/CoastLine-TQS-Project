package pt.ua.coastline.identity;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Stateless API secured with bearer JWTs (issued by {@link TokenService}).
 * Per-role rules (US1.2): operator actions (changing a vehicle's state, registering hubs and vehicles) need
 * OPERATOR or ADMIN, account administration needs ADMIN, the KPI report (US8.1), the season calendar and the zone caps
 * (US4.1) need MUNICIPALITY_MANAGER or ADMIN, and unlocking or booking a vehicle (US3.2) needs TOURIST; without a
 * token the answer is 401, with a token of another role 403. Vehicle availability, pass offers, trip rules, sign-up,
 * login, API documentation and the documented operational endpoints stay open. Any endpoint without an explicit rule
 * is denied.
 * CSRF protection is off because no cookies or sessions are used.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/signup", "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/vehicles/available", "/api/passes/offers", "/api/rules")
                                .permitAll()
                        .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs",
                                "/v3/api-docs/**", "/actuator/health", "/actuator/health/**", "/actuator/info",
                                "/actuator/prometheus")
                                .permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/auth/me").authenticated()
                        .requestMatchers("/api/admin/**").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.GET, "/api/maintenance/technicians")
                                .hasAnyRole(Role.OPERATOR.name(), Role.ADMIN.name())
                        .requestMatchers(HttpMethod.POST, "/api/maintenance/tickets")
                                .hasAnyRole(Role.OPERATOR.name(), Role.ADMIN.name())
                        .requestMatchers(HttpMethod.GET, "/api/maintenance/tickets")
                                .hasRole(Role.TECHNICIAN.name())
                        .requestMatchers(HttpMethod.PATCH, "/api/maintenance/tickets/*/complete")
                                .hasRole(Role.TECHNICIAN.name())
                        .requestMatchers("/api/kpis/**", "/api/seasons/**", "/api/zones/**", "/api/rules")
                                .hasAnyRole(Role.MUNICIPALITY_MANAGER.name(), Role.ADMIN.name())
                        .requestMatchers(HttpMethod.GET, "/api/vehicles")
                                .hasAnyRole(Role.OPERATOR.name(), Role.ADMIN.name(), Role.TECHNICIAN.name())
                        .requestMatchers(HttpMethod.GET, "/api/fleet/status")
                                .hasAnyRole(Role.OPERATOR.name(), Role.ADMIN.name())
                        .requestMatchers(HttpMethod.PUT, "/api/vehicles/*/status")
                                .hasAnyRole(Role.OPERATOR.name(), Role.ADMIN.name())
                        .requestMatchers(HttpMethod.GET, "/api/hubs")
                                .hasAnyRole(Role.OPERATOR.name(), Role.ADMIN.name(), Role.MUNICIPALITY_MANAGER.name())
                        .requestMatchers(HttpMethod.POST, "/api/hubs", "/api/vehicles")
                                .hasAnyRole(Role.OPERATOR.name(), Role.ADMIN.name())
                                .requestMatchers("/api/trips/**", "/api/bookings/**", "/api/passes/**", "/api/dashboard")
                                .hasRole(Role.TOURIST.name())
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
        return http.build();
    }

    /** Roles travel in the token's "roles" claim and become ROLE_* authorities, which the rules above check. */
    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName(TokenService.ROLES_CLAIM);
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
