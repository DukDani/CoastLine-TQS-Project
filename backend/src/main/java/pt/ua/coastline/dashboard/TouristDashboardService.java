package pt.ua.coastline.dashboard;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.pass.Pass;
import pt.ua.coastline.pass.PassDto;
import pt.ua.coastline.pass.PassRepository;
import pt.ua.coastline.pass.PassStatus;
import pt.ua.coastline.trip.OvertimePolicy;
import pt.ua.coastline.trip.Trip;
import pt.ua.coastline.trip.TripRepository;

/**
 * US3.4: a tourist's active and past trips, passes and charges, read only for the caller. The overtime (BR5) and the
 * deposit hold (BR7) are worked out from the trips and passes; charging them through the payment sandbox is US2.2.
 */
@Service
public class TouristDashboardService {

    private final TripRepository trips;
    private final PassRepository passes;
    private final OvertimePolicy overtime;
    private final Clock clock;
    private final long depositCents;

    public TouristDashboardService(
            TripRepository trips,
            PassRepository passes,
            OvertimePolicy overtime,
            Clock clock,
            @Value("${coastline.passes.deposit-hold-cents:2000}") long depositCents) {
        this.trips = trips;
        this.passes = passes;
        this.overtime = overtime;
        this.clock = clock;
        this.depositCents = depositCents;
    }

    @Transactional(readOnly = true)
    public TouristDashboardDto dashboardOf(String userEmail) {
        Instant now = clock.instant();
        List<Trip> myTrips = trips.findByUserEmailOrderByStartedAtDesc(userEmail);
        List<Pass> myPasses = passes.findByUserEmailOrderByPurchasedAtDesc(userEmail);

        Optional<Trip> active = myTrips.stream().filter(trip -> trip.getEndedAt() == null).findFirst();
        List<DashboardTripDto> past = myTrips.stream()
                .filter(trip -> trip.getEndedAt() != null)
                .map(trip -> toDto(trip, now))
                .toList();

        List<ChargeDto> charges = new ArrayList<>();
        for (Pass pass : myPasses) {
            charges.add(new ChargeDto(ChargeType.PASS, label(pass), pass.getPriceCents(), pass.getPurchasedAt(),
                    ChargeStatus.CHARGED));
            if (pass.getStartedAt() != null) {
                boolean held = depositHeld(pass, active, now);
                charges.add(new ChargeDto(ChargeType.DEPOSIT_HOLD, "Deposit for " + label(pass), depositCents,
                        pass.getStartedAt(), held ? ChargeStatus.HELD : ChargeStatus.RELEASED));
            }
        }
        for (DashboardTripDto trip : past) {
            if (trip.costCents() > 0) {
                charges.add(new ChargeDto(ChargeType.OVERTIME,
                        trip.overtimeMinutes() + " min overtime on " + trip.vehicleCode(), trip.costCents(),
                        trip.endedAt(), ChargeStatus.CHARGED));
            }
        }
        charges.sort(Comparator.comparing(ChargeDto::at).reversed());
        long total = charges.stream()
                .filter(charge -> charge.status() == ChargeStatus.CHARGED)
                .mapToLong(ChargeDto::amountCents)
                .sum();

        return new TouristDashboardDto(
                active.map(trip -> toDto(trip, now)).orElse(null),
                past,
                currentPass(myPasses, now).map(pass -> PassDto.from(pass, now)).orElse(null),
                myPasses.stream().map(pass -> PassDto.from(pass, now)).toList(),
                charges,
                total);
    }

    private DashboardTripDto toDto(Trip trip, Instant now) {
        Instant end = trip.getEndedAt() != null ? trip.getEndedAt() : now;
        Duration duration = Duration.between(trip.getStartedAt(), end);
        return new DashboardTripDto(trip.getId(), trip.getVehicleCode(), trip.getStartedAt(), trip.getEndedAt(),
                OvertimePolicy.minutes(duration), overtime.overtimeMinutes(duration, trip.getMaxTripMinutes()),
                overtime.overtimeCents(duration, trip.getMaxTripMinutes()));
    }

    /**
     * BR7: the hold lasts while the pass runs. A single trip has no validity of its own, so its deposit is held
     * while the trip it paid for is still going.
     */
    private static boolean depositHeld(Pass pass, Optional<Trip> active, Instant now) {
        if (pass.getProduct().isSingleTrip()) {
            return active.map(trip -> Objects.equals(trip.getPassId(), pass.getId())).orElse(false);
        }
        return pass.statusAt(now) == PassStatus.ACTIVE;
    }

    /** The running pass that ends soonest, otherwise the oldest one not yet used: the one the next unlock takes. */
    private static Optional<Pass> currentPass(List<Pass> mine, Instant now) {
        Optional<Pass> running = mine.stream()
                .filter(pass -> pass.statusAt(now) == PassStatus.ACTIVE)
                .min(Comparator.comparing(Pass::getValidUntil));
        if (running.isPresent()) {
            return running;
        }
        return mine.stream()
                .filter(pass -> pass.statusAt(now) == PassStatus.NOT_STARTED)
                .min(Comparator.comparing(Pass::getPurchasedAt));
    }

    private static String label(Pass pass) {
        String product = pass.getProduct().name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return pass.getProduct().isSingleTrip() ? product : product + " pass";
    }
}
