package pt.ua.coastline.common;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * One clock for business rules that depend on the date (e.g. BR1 age on the day of sign-up), so tests can fix it.
 * The service runs in a Portuguese town, so "today" is the date in Lisbon.
 */
@Configuration
public class TimeConfig {

    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("Europe/Lisbon"));
    }

}
