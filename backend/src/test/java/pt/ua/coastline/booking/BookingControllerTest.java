package pt.ua.coastline.booking;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.trip.ActiveTripException;
import pt.ua.coastline.trip.TripDto;
import pt.ua.coastline.trip.VehicleNotAvailableException;
import pt.ua.coastline.vehicle.VehicleNotFoundException;

@WebMvcTest(BookingController.class)
class BookingControllerTest {

    private static final String ANA = "ana.viagem@example.com";
    private static final String BODY =
            "{\"vehicleCode\":\"UB-001\",\"startsAt\":\"2026-12-05T11:00:00Z\",\"endsAt\":\"2026-12-05T12:00:00Z\"}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private BookingService service;

    private static RequestPostProcessor tourist() {
        return jwt().jwt(token -> token.subject(ANA))
                .authorities(new SimpleGrantedAuthority("ROLE_" + Role.TOURIST.name()));
    }

    private ResultActions book(RequestPostProcessor auth) throws Exception {
        return mvc.perform(post("/api/bookings").with(auth).contentType(MediaType.APPLICATION_JSON).content(BODY));
    }

    private ResultActions unlock(RequestPostProcessor auth) throws Exception {
        return mvc.perform(post("/api/bookings/7/unlock").with(auth));
    }

    private ResultActions list(RequestPostProcessor auth) throws Exception {
        return mvc.perform(get("/api/bookings").with(auth));
    }

    @Test
    void aTouristGetsTheirReservationHistory() throws Exception {
        when(service.list(ANA)).thenReturn(List.of(new BookingDto(7L, "UB-001",
                Instant.parse("2026-12-05T11:00:00Z"), Instant.parse("2026-12-05T12:00:00Z"), BookingStatus.BOOKED)));

        list(tourist()).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].vehicleCode").value("UB-001"));
    }

    @Test
    void aTouristBooksAVehicle() throws Exception {
        when(service.book(eq(ANA), any(BookingRequest.class))).thenReturn(new BookingDto(7L, "UB-001",
                Instant.parse("2026-12-05T11:00:00Z"), Instant.parse("2026-12-05T12:00:00Z"), BookingStatus.BOOKED));

        book(tourist())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.vehicleCode").value("UB-001"))
                .andExpect(jsonPath("$.status").value("BOOKED"));
    }

    @Test
    void aTouristUnlocksABooking() throws Exception {
        when(service.unlock(ANA, 7L)).thenReturn(new TripDto(5L, "UB-001", Instant.parse("2026-12-05T11:00:00Z")));

        unlock(tourist()).andExpect(status().isCreated()).andExpect(jsonPath("$.vehicleCode").value("UB-001"));
    }

    @Test
    void withoutATokenTheRequestNeedsAuthentication() throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/bookings/7/unlock")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/bookings")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = "TOURIST", mode = EnumSource.Mode.EXCLUDE)
    void anyOtherRoleIsForbidden(Role role) throws Exception {
        RequestPostProcessor other = jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));

        book(other).andExpect(status().isForbidden());
        unlock(other).andExpect(status().isForbidden());
        list(other).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void aMissingEndIsABadRequest() throws Exception {
        mvc.perform(post("/api/bookings").with(tourist()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleCode\":\"UB-001\",\"startsAt\":\"2026-12-05T11:00:00Z\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void anInvalidPeriodIsABadRequest() throws Exception {
        when(service.book(eq(ANA), any(BookingRequest.class))).thenThrow(new InvalidBookingPeriodException());

        book(tourist()).andExpect(status().isBadRequest());
    }

    @Test
    void anUnknownVehicleOrBookingIsNotFound() throws Exception {
        when(service.book(eq(ANA), any(BookingRequest.class))).thenThrow(new VehicleNotFoundException("UB-001"));
        when(service.unlock(ANA, 7L)).thenThrow(new BookingNotFoundException(7L));

        book(tourist()).andExpect(status().isNotFound());
        unlock(tourist()).andExpect(status().isNotFound());
    }

    @Test
    void someoneElsesBookingIsForbidden() throws Exception {
        when(service.unlock(ANA, 7L)).thenThrow(new NotYourBookingException(7L));

        unlock(tourist()).andExpect(status().isForbidden());
    }

    @Test
    void anOverlapAndAVehicleNotAvailableAreConflictsBR10() throws Exception {
        when(service.book(eq(ANA), any(BookingRequest.class)))
                .thenThrow(new BookingOverlapException("UB-001"))
                .thenThrow(new VehicleNotAvailableException("UB-001"));

        book(tourist()).andExpect(status().isConflict());
        book(tourist()).andExpect(status().isConflict());
    }

    @Test
    void anExpiredOrEarlyBookingAndAnActiveTripAreConflictsBR9BR11() throws Exception {
        when(service.unlock(ANA, 7L))
                .thenThrow(new BookingNotUnlockableException(7L))
                .thenThrow(new ActiveTripException(ANA));

        unlock(tourist()).andExpect(status().isConflict());
        unlock(tourist()).andExpect(status().isConflict());
    }
}
