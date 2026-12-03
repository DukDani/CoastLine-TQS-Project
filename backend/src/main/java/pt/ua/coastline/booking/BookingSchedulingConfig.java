package pt.ua.coastline.booking;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on the periodic expiry of unstarted bookings (BR11). */
@Configuration
@EnableScheduling
public class BookingSchedulingConfig {
}
