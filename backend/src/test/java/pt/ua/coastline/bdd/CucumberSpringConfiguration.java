package pt.ua.coastline.bdd;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import pt.ua.coastline.TestcontainersConfiguration;

@CucumberContextConfiguration
// the booking expiry job runs only when a scenario asks for it, not in the background (BR11 scenarios)
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "coastline.booking.expiry-check-interval=PT24H",
                "coastline.maintenance.high-season-start=--01-01",
                "coastline.maintenance.high-season-end=--12-31"
        })
@Import(TestcontainersConfiguration.class)
public class CucumberSpringConfiguration {
}
