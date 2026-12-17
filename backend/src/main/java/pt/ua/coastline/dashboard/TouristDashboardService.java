package pt.ua.coastline.dashboard;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.pass.Deposit;
import pt.ua.coastline.pass.DepositRepository;
import pt.ua.coastline.pass.Pass;
import pt.ua.coastline.pass.PassDto;
import pt.ua.coastline.pass.PassRepository;
import pt.ua.coastline.pass.PassStatus;
import pt.ua.coastline.trip.OvertimeCharge;
import pt.ua.coastline.trip.OvertimeChargeRepository;
import pt.ua.coastline.trip.OvertimeChargeStatus;
import pt.ua.coastline.trip.OvertimePolicy;
import pt.ua.coastline.trip.Trip;
import pt.ua.coastline.trip.TripRepository;

/**
 * US3.4: a tourist's active and past trips, passes and charges, read only for the caller. Deposits (BR7) and overtime
 * (BR5) are shown as they were held and charged (US2.2). Trips and passes from before US2.2 have neither, so for them
 * both are worked out from the trips and passes, as before.
 */
@Service
public class TouristDashboardService {

    private final TripRepository trips;
    private final PassRepository passes;
    private final DepositRepository deposits;
    private final OvertimeChargeRepository overtimeCharges;
    private final OvertimePolicy overtime;
    private final Clock clock;
    private final long depositCents;

    public TouristDashboardService(
            TripRepository trips,
            PassRepository passes,
            DepositRepository deposits,
            OvertimeChargeRepository overtimeCharges,
            OvertimePolicy overtime,
            Clock clock,
            @Value("${coastline.passes.deposit-hold-cents:2000}") long depositCents) {
        this.trips = trips;
        this.passes = passes;
        this.deposits = deposits;
        this.overtimeCharges = overtimeCharges;
        this.overtime = overtime;
        this.clock = clock;
        this.depositCents = depositCents;
    }

    @Transactional(readOnly = true)
    public TouristDashboardDto dashboardOf(String userEmail) {
        Instant now = clock.instant();
        List<Trip> myTrips = trips.findByUserEmailOrderByStartedAtDesc(userEmail);
        List<Pass> myPasses = passes.findByUserEmailOrderByPurchasedAtDesc(userEmail);

        Map<Long, Deposit> depositOfPass = deposits.findByUserEmailOrderByHeldAtDesc(userEmail).stream()
                .collect(Collectors.toMap(Deposit::getPassId, Function.identity()));
        Map<Long, OvertimeCharge> chargeOfTrip = overtimeCharges.findByUserEmailOrderByChargedAtDesc(userEmail).stream()
                .collect(Collectors.toMap(OvertimeCharge::getTripId, Function.identity()));

        Optional<Trip> active = myTrips.stream().filter(trip -> trip.getEndedAt() == null).findFirst();
        List<DashboardTripDto> past = myTrips.stream()
                .filter(trip -> trip.getEndedAt() != null)
                .map(trip -> toDto(trip, now, chargeOfTrip.get(trip.getId())))
                .toList();

        List<ChargeDto> charges = new ArrayList<>();
        for (Pass pass : myPasses) {
            charges.add(new ChargeDto(ChargeType.PASS, label(pass), pass.getPriceCents(), pass.getPurchasedAt(),
                    ChargeStatus.CHARGED));
            Deposit deposit = depositOfPass.get(pass.getId());
            if (deposit != null) {
                charges.add(depositCharge(pass, deposit));
            } else if (pass.getStartedAt() != null) {
                boolean held = depositHeld(pass, active, now);
                charges.add(new ChargeDto(ChargeType.DEPOSIT_HOLD, "Deposit for " + label(pass), depositCents,
                        pass.getStartedAt(), held ? ChargeStatus.HELD : ChargeStatus.RELEASED));
            }
        }
        for (DashboardTripDto trip : past) {
            OvertimeCharge charged = chargeOfTrip.get(trip.id());
            if (charged != null) {
                charges.add(new ChargeDto(ChargeType.OVERTIME, overtimeLabel(trip), charged.getAmountCents(),
                        charged.getChargedAt(), charged.getStatus() == OvertimeChargeStatus.PAID
                                ? ChargeStatus.CHARGED : ChargeStatus.UNPAID));
            } else if (trip.costCents() > 0) {
                charges.add(new ChargeDto(ChargeType.OVERTIME, overtimeLabel(trip), trip.costCents(), trip.endedAt(),
                        ChargeStatus.CHARGED));
            }
        }
        charges.sort(Comparator.comparing(ChargeDto::at).reversed());
        long total = charges.stream()
                .filter(charge -> charge.status() == ChargeStatus.CHARGED)
                .mapToLong(ChargeDto::amountCents)
                .sum();

        return new TouristDashboardDto(
                active.map(trip -> toDto(trip, now, null)).orElse(null),
                past,
                currentPass(myPasses, now).map(pass -> PassDto.from(pass, now)).orElse(null),
                myPasses.stream().map(pass -> PassDto.from(pass, now)).toList(),
                charges,
                total);
    }

    /** The trip's overtime as it was charged, or as BR5 gives it for a trip still running or from before US2.2. */
    private DashboardTripDto toDto(Trip trip, Instant now, OvertimeCharge charged) {
        Instant end = trip.getEndedAt() != null ? trip.getEndedAt() : now;
        long minutes = OvertimePolicy.minutes(Duration.between(trip.getStartedAt(), end));
        long overtimeMinutes = charged != null ? charged.getMinutes()
                : overtime.overtimeMinutes(trip.getStartedAt(), end, trip.getBookedUntil(), trip.getMaxTripMinutes());
        long cents = charged != null ? charged.getAmountCents() : overtime.centsFor(overtimeMinutes);
        return new DashboardTripDto(trip.getId(), trip.getVehicleCode(), trip.getStartedAt(), trip.getEndedAt(),
                minutes, overtimeMinutes, cents);
    }

    private static ChargeDto depositCharge(Pass pass, Deposit deposit) {
        String description = "Deposit for " + label(pass);
        ChargeStatus status = switch (deposit.getStatus()) {
            case HELD -> ChargeStatus.HELD;
            case RELEASED -> ChargeStatus.RELEASED;
            case CAPTURED -> ChargeStatus.CAPTURED;
        };
        if (status == ChargeStatus.CAPTURED) {
            description += String.format(Locale.ROOT, ", EUR %d.%02d kept for unpaid overtime",
                    deposit.getCapturedCents() / 100, deposit.getCapturedCents() % 100);
        }
        return new ChargeDto(ChargeType.DEPOSIT_HOLD, description, deposit.getAmountCents(), deposit.getHeldAt(), status);
    }

    private static String overtimeLabel(DashboardTripDto trip) {
        return trip.overtimeMinutes() + " min overtime on " + trip.vehicleCode();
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
