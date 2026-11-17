package pt.ua.coastline;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CoastlineApplicationIT {

    @Test
    void contextLoads() {
        // Fails if Flyway migrations, JPA validation or AMQP wiring are broken.
    }
}
