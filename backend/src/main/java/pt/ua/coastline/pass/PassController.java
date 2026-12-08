package pt.ua.coastline.pass;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/passes")
@RequiredArgsConstructor
public class PassController {

    private final PassService service;

    /** Public, so anyone can compare before signing up: every product at today's season price (BR8). */
    @GetMapping("/offers")
    public PassOffersDto offers() {
        return service.offers();
    }

    /** Tourist buys a product with a card. 201 when paid, 402 when the card is declined (nothing is bought). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PassDto buy(@AuthenticationPrincipal Jwt token, @Valid @RequestBody PurchaseRequest request) {
        return service.buy(token.getSubject(), request);
    }

    /** The authenticated tourist's passes, newest first, with their status (BR6). */
    @GetMapping
    public List<PassDto> list(@AuthenticationPrincipal Jwt token) {
        return service.list(token.getSubject());
    }
}
