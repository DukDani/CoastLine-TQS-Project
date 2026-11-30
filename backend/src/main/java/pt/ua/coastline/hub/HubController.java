package pt.ua.coastline.hub;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/hubs")
@RequiredArgsConstructor
public class HubController {

    private final HubService service;

    /** Registers a hub. 201 on success, 409 if the code already exists, 400 if the body is invalid. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HubDto register(@Valid @RequestBody HubRequest request) {
        return service.register(request);
    }
}
