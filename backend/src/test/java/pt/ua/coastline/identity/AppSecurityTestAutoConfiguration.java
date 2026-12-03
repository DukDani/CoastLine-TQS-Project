package pt.ua.coastline.identity;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.context.annotation.Import;

/**
 * Brings the application's security rules into every {@code @WebMvcTest} slice (registered in
 * META-INF/spring/...AutoConfigureMockMvc.imports). Ordered before Spring Boot's default web security, which then
 * backs off, so controller tests see the same open and secured endpoints as the running application.
 */
@AutoConfiguration(before = ServletWebSecurityAutoConfiguration.class)
@Import({SecurityConfig.class, JwtConfig.class})
public class AppSecurityTestAutoConfiguration {
}
