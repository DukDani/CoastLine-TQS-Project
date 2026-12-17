package pt.ua.coastline.bdd;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import pt.ua.coastline.TestcontainersConfiguration;

@CucumberContextConfiguration
// the booking expiry and deposit settlement jobs run only when a scenario asks for them, not in the background
// (BR11 and BR7 scenarios)
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "coastline.booking.expiry-check-interval=PT24H",
            "coastline.passes.deposit-settle-interval=PT24H"
        })
@Import({TestcontainersConfiguration.class, CucumberSpringConfiguration.MaintenanceClockTestConfiguration.class})
public class CucumberSpringConfiguration {

    @TestConfiguration(proxyBeanMethods = false)
    static class MaintenanceClockTestConfiguration {

        @Bean
        @Primary
        MutableMaintenanceClock mutableMaintenanceClock() {
            return new MutableMaintenanceClock();
        }
    }
}
