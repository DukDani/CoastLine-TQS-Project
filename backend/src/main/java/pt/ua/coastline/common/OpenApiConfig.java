package pt.ua.coastline.common;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Describes the API and groups its endpoints in Swagger UI. */
@Configuration
public class OpenApiConfig {

    public static final String TAG_AUTH = "Authentication";
    public static final String TAG_ADMIN = "Administration";
    public static final String TAG_VEHICLES = "Vehicles";
    public static final String TAG_FLEET = "Fleet operations";
    public static final String TAG_TRIPS = "Trips";
    public static final String TAG_BOOKINGS = "Bookings";
    public static final String TAG_KPIS = "KPIs";
    public static final String TAG_PASSES = "Passes";
    public static final String TAG_MAINTENANCE = "Maintenance";
    public static final String TAG_SEASONAL_RULES = "Seasonal rules";

    @Bean
    OpenAPI coastlineOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("CoastLine API")
                        .version("v1")
                        .description("""
                                Shared micromobility for a coastal town: tourists find, book and ride e-bikes and \
                                e-scooters from hubs; operators run the fleet; municipality managers follow the KPIs.

                                **Authentication.** Sign up with `POST /api/auth/signup` and log in with \
                                `POST /api/auth/login`. Protected endpoints expect the token as \
                                `Authorization: Bearer <accessToken>`; the role each one needs is in its description.

                                **Errors** are RFC 9457 problem details (`application/problem+json`) with a `detail` \
                                that explains the refusal."""))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")))
                .tags(List.of(
                        new Tag().name(TAG_AUTH).description("Sign up, log in and read the logged-in account"),
                        new Tag().name(TAG_VEHICLES).description("Fleet and availability, as tourists and staff see it"),
                        new Tag().name(TAG_TRIPS).description("Tourist rides: unlock now, end at a hub, history"),
                        new Tag().name(TAG_BOOKINGS).description("Tourist reservations for later, and unlocking them"),
                        new Tag().name(TAG_PASSES).description("Seasonal prices, and the passes a tourist needs to unlock"),
                        new Tag().name(TAG_FLEET).description("Operator actions: register hubs and vehicles, change status"),
                        new Tag().name(TAG_MAINTENANCE).description("Repair tickets: operators open them, technicians close them"),
                        new Tag().name(TAG_SEASONAL_RULES).description("Municipality rules that follow the season calendar"),
                        new Tag().name(TAG_KPIS).description("Business KPIs for municipality managers"),
                        new Tag().name(TAG_ADMIN).description("Accounts and roles, for administrators")));
    }
}
