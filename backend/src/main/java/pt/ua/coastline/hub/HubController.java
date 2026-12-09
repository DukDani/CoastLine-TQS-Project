package pt.ua.coastline.hub;

import static pt.ua.coastline.common.OpenApiConfig.TAG_FLEET;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/hubs")
@RequiredArgsConstructor
@Tag(name = TAG_FLEET)
public class HubController {

    private final HubService service;

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping
    @Operation(summary = "List the hubs",
            description = "OPERATOR, ADMIN or MUNICIPALITY_MANAGER. Every hub by code, with its capacity (BR3) and the "
                    + "zone whose seasonal cap also applies to it, if any (US4.1).")
    @ApiResponse(responseCode = "200", description = "The hubs")
    @ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
    @ApiResponse(responseCode = "403", description = "The caller is not an OPERATOR, ADMIN or MUNICIPALITY_MANAGER")
    public List<HubDto> list() {
        return service.list();
    }

    /** Registers a hub. 201 on success, 409 if the code already exists, 400 if the body is invalid. */
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a hub",
            description = "OPERATOR or ADMIN. A hub is a parking area with a position and a capacity (BR3).")
    @ApiResponse(responseCode = "201", description = "Hub registered")
    @ApiResponse(responseCode = "400", description = "Invalid body: missing field, coordinates out of range or capacity below 1")
    @ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
    @ApiResponse(responseCode = "403", description = "The caller is not an OPERATOR or ADMIN")
    @ApiResponse(responseCode = "409", description = "A hub with this code already exists")
    public HubDto register(@Valid @RequestBody HubRequest request) {
        return service.register(request);
    }
}
