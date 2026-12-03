package pt.ua.coastline.kpi;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.coastline.vehicle.VehicleStatus;

@Service
public class KpiService {

    private static final long MAX_PERIOD_DAYS = 366;

    private final VehicleStatusHistoryRepository historyRepository;
    private final TechnicalMetricsService technicalMetricsService;
    private final Clock clock;
    private final int availabilityTargetPercent;

    public KpiService(
            VehicleStatusHistoryRepository historyRepository,
            TechnicalMetricsService technicalMetricsService,
            Clock clock,
            @Value("${coastline.kpis.availability-target-percent:97}") int availabilityTargetPercent) {
        this.historyRepository = historyRepository;
        this.technicalMetricsService = technicalMetricsService;
        this.clock = clock;
        this.availabilityTargetPercent = availabilityTargetPercent;
    }

    @Transactional(readOnly = true)
    public KpiReportDto report(LocalDate from, LocalDate to, KpiSeason season) {
        validatePeriod(from, to);
        Instant start = from.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant endExclusive = to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant now = clock.instant();
        List<VehicleStatusHistory> events = historyRepository
                .findByChangedAtLessThanOrderByVehicleCodeAscChangedAtAsc(endExclusive);
        Instant historyAvailableFrom = events.stream()
                .filter(event -> event.getEventKind().equals("SNAPSHOT"))
                .map(VehicleStatusHistory::getChangedAt)
                .min(Instant::compareTo)
                .orElse(null);
        Instant measuredFrom = historyAvailableFrom == null || start.isAfter(historyAvailableFrom)
                ? start
                : historyAvailableFrom;
        Instant measuredUntil = endExclusive.isBefore(now) ? endExclusive : now;
        boolean hasHistory = historyAvailableFrom != null && measuredFrom.isBefore(measuredUntil);
        boolean historyComplete = hasHistory
                && !start.isBefore(historyAvailableFrom)
                && !endExclusive.isAfter(now);

        BusinessTotals totals = hasHistory
                ? calculate(events, measuredFrom, measuredUntil)
                : BusinessTotals.empty();
        double periodDays = hasHistory
                ? Duration.between(measuredFrom, measuredUntil).toMillis() / 86_400_000.0
                : 1;

        return new KpiReportDto(
                from,
                to,
                season,
                ratioPercent(totals.inUseMillis(), totals.activeMillis()),
                ratioPercent(totals.availableMillis(), totals.activeMillis()),
                availabilityTargetPercent,
                hasHistory ? totals.completedTrips() / periodDays : null,
                hasHistory && totals.completedRepairs() > 0
                        ? totals.repairMillis() / (double) totals.completedRepairs() / 3_600_000.0
                        : null,
                historyComplete,
                historyAvailableFrom,
                technicalMetricsService.metrics());
    }

    private static BusinessTotals calculate(List<VehicleStatusHistory> events, Instant start, Instant end) {
        Map<String, List<VehicleStatusHistory>> byVehicle = new HashMap<>();
        for (VehicleStatusHistory event : events) {
            byVehicle.computeIfAbsent(event.getVehicleCode(), ignored -> new ArrayList<>()).add(event);
        }

        long activeMillis = 0;
        long availableMillis = 0;
        long inUseMillis = 0;
        long completedTrips = 0;
        long repairMillis = 0;
        long completedRepairs = 0;

        for (List<VehicleStatusHistory> vehicleEvents : byVehicle.values()) {
            VehicleStatusHistory baseline = null;
            int nextIndex = 0;
            for (; nextIndex < vehicleEvents.size(); nextIndex++) {
                VehicleStatusHistory event = vehicleEvents.get(nextIndex);
                if (event.getChangedAt().isAfter(start)) {
                    break;
                }
                baseline = event;
            }

            VehicleStatus state;
            Instant cursor;
            if (baseline == null) {
                if (nextIndex >= vehicleEvents.size()
                        || !vehicleEvents.get(nextIndex).getEventKind().equals("REGISTERED")) {
                    continue;
                }
                baseline = vehicleEvents.get(nextIndex++);
                state = VehicleStatus.valueOf(baseline.getToStatus());
                cursor = baseline.getChangedAt();
            } else {
                state = VehicleStatus.valueOf(baseline.getToStatus());
                cursor = start;
            }

            Instant maintenanceStartedAt = state == VehicleStatus.MAINTENANCE
                    && !baseline.getEventKind().equals("SNAPSHOT")
                    ? baseline.getChangedAt()
                    : null;

            for (; nextIndex < vehicleEvents.size(); nextIndex++) {
                VehicleStatusHistory event = vehicleEvents.get(nextIndex);
                Instant changedAt = event.getChangedAt();
                if (!changedAt.isAfter(cursor)) {
                    continue;
                }
                if (changedAt.isAfter(end)) {
                    break;
                }

                long interval = Duration.between(cursor, changedAt).toMillis();
                if (isActive(state)) {
                    activeMillis += interval;
                    if (state == VehicleStatus.AVAILABLE) {
                        availableMillis += interval;
                    } else if (state == VehicleStatus.IN_USE) {
                        inUseMillis += interval;
                    }
                }
                VehicleStatus nextState = VehicleStatus.valueOf(event.getToStatus());
                VehicleStatus previousState = VehicleStatus.valueOf(event.getFromStatus());
                if (previousState == VehicleStatus.IN_USE) {
                    completedTrips++;
                }
                if (previousState == VehicleStatus.MAINTENANCE
                        && nextState == VehicleStatus.AVAILABLE
                        && maintenanceStartedAt != null) {
                    repairMillis += Duration.between(maintenanceStartedAt, changedAt).toMillis();
                    completedRepairs++;
                }
                maintenanceStartedAt = nextState == VehicleStatus.MAINTENANCE ? changedAt : null;
                state = nextState;
                cursor = changedAt;
            }

            long trailingInterval = Duration.between(cursor, end).toMillis();
            if (isActive(state)) {
                activeMillis += trailingInterval;
                if (state == VehicleStatus.AVAILABLE) {
                    availableMillis += trailingInterval;
                } else if (state == VehicleStatus.IN_USE) {
                    inUseMillis += trailingInterval;
                }
            }
        }
        return new BusinessTotals(activeMillis, availableMillis, inUseMillis, completedTrips,
                repairMillis, completedRepairs);
    }

    private static void validatePeriod(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            throw new IllegalArgumentException("The period start must be on or before its end");
        }
        long selectedDays = ChronoUnit.DAYS.between(from, to) + 1;
        if (selectedDays > MAX_PERIOD_DAYS) {
            throw new IllegalArgumentException("The selected period cannot exceed 366 days");
        }
    }

    private static boolean isActive(VehicleStatus status) {
        return status != VehicleStatus.RETIRED && status != VehicleStatus.INACTIVE;
    }

    private static Double ratioPercent(long numerator, long denominator) {
        return denominator == 0 ? null : numerator * 100.0 / denominator;
    }

    private record BusinessTotals(
            long activeMillis,
            long availableMillis,
            long inUseMillis,
            long completedTrips,
            long repairMillis,
            long completedRepairs) {
        static BusinessTotals empty() {
            return new BusinessTotals(0, 0, 0, 0, 0, 0);
        }
    }
}
