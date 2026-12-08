package pt.ua.coastline.dashboard;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final TouristDashboardService service;

    /** US3.4: the caller's own trips, passes and charges; there is no way to ask for another tourist's. */
    @GetMapping
    public TouristDashboardDto mine(@AuthenticationPrincipal Jwt token) {
        return service.dashboardOf(token.getSubject());
    }
}
