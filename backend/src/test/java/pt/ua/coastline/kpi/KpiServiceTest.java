package pt.ua.coastline.kpi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.assertj.core.data.Offset;

@ExtendWith(MockitoExtension.class)
class KpiServiceTest {

    /** "Now" for the service: fixed, so the current-day case does not depend on the time the build runs. */
    private static final Instant NOW = Instant.parse("2026-12-03T12:00:00Z");
    private static final Instant SNAPSHOT_AT = Instant.parse("2026-09-30T00:00:00Z");
    private static final LocalDate FROM = LocalDate.parse("2026-10-01");

    @Mock
    private VehicleStatusHistoryRepository historyRepository;

    @Mock
    private TechnicalMetricsService technicalMetricsService;

    private KpiService service;

    @BeforeEach
    void setUp() {
        service = new KpiService(historyRepository, technicalMetricsService, Clock.fixed(NOW, ZoneOffset.UTC), 97);
        lenient().when(technicalMetricsService.metrics()).thenReturn(new TechnicalMetricsDto(
                null, 0, 500, null, 1, null, 0, 5, Instant.now()));
    }

    @Test
    void calculatesUtilizationAvailabilityTripsAndCompletedRepairTime() {
        Instant start = FROM.atStartOfDay(ZoneOffset.UTC).toInstant();
        List<VehicleStatusHistory> events = List.of(
                event("EB-001", null, "AVAILABLE", "SNAPSHOT", SNAPSHOT_AT),
                event("EB-001", "AVAILABLE", "IN_USE", "TRANSITION", start.plusSeconds(10 * 3600)),
                event("EB-001", "IN_USE", "MAINTENANCE", "TRANSITION", start.plusSeconds(12 * 3600)),
                event("EB-001", "MAINTENANCE", "AVAILABLE", "TRANSITION", start.plusSeconds(16 * 3600)));
        when(historyRepository.findByChangedAtLessThanOrderByVehicleCodeAscChangedAtAsc(
                FROM.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant())).thenReturn(events);

        KpiReportDto report = service.report(FROM, FROM, KpiSeason.CUSTOM);

        assertThat(report.historyComplete()).isTrue();
        assertThat(report.availabilityTargetPercent()).isEqualTo(97);
        assertThat(report.utilizationPercent()).isCloseTo(2.0 / 24 * 100, Offset.offset(0.001));
        assertThat(report.availabilityPercent()).isEqualTo(75.0);
        assertThat(report.tripsPerDay()).isEqualTo(1.0);
        assertThat(report.averageRepairHours()).isEqualTo(4.0);
    }

    @Test
    void calculatesCurrentDayFromFirstSnapshotAndMarksThePeriodPartial() {
        LocalDate today = LocalDate.ofInstant(NOW, ZoneOffset.UTC);
        Instant now = NOW;
        Instant snapshotAt = now.minusSeconds(120);
        List<VehicleStatusHistory> events = List.of(
                event("EB-001", null, "AVAILABLE", "SNAPSHOT", snapshotAt),
                event("EB-001", "AVAILABLE", "MAINTENANCE", "TRANSITION", now.minusSeconds(60)));
        when(historyRepository.findByChangedAtLessThanOrderByVehicleCodeAscChangedAtAsc(
                today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant())).thenReturn(events);

        KpiReportDto report = service.report(today, today, KpiSeason.CUSTOM);

        assertThat(report.historyComplete()).isFalse();
        assertThat(report.historyAvailableFrom()).isEqualTo(snapshotAt);
        assertThat(report.availabilityPercent()).isCloseTo(50.0, Offset.offset(0.01));
        assertThat(report.utilizationPercent()).isEqualTo(0.0);
        assertThat(report.tripsPerDay()).isEqualTo(0.0);
    }

    @Test
    void countsTheCurrentDayFromMidnightWhenTheSnapshotIsFromTheDayBefore() {
        Instant justAfterMidnight = Instant.parse("2026-12-03T00:01:30Z");
        KpiService earlyService = new KpiService(historyRepository, technicalMetricsService,
                Clock.fixed(justAfterMidnight, ZoneOffset.UTC), 97);
        LocalDate today = LocalDate.parse("2026-12-03");
        List<VehicleStatusHistory> events = List.of(
                event("EB-001", null, "AVAILABLE", "SNAPSHOT", Instant.parse("2026-12-02T23:59:30Z")),
                event("EB-001", "AVAILABLE", "MAINTENANCE", "TRANSITION", Instant.parse("2026-12-03T00:00:30Z")));
        when(historyRepository.findByChangedAtLessThanOrderByVehicleCodeAscChangedAtAsc(
                today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant())).thenReturn(events);

        KpiReportDto report = earlyService.report(today, today, KpiSeason.CUSTOM);

        // 30 s available, then 60 s in maintenance, measured from midnight until now
        assertThat(report.availabilityPercent()).isCloseTo(100.0 / 3, Offset.offset(0.01));
        assertThat(report.historyComplete()).isFalse();
    }

    @Test
    void returnsBlankBusinessMetricsForASelectionBeforeHistoryStarted() {
        when(historyRepository.findByChangedAtLessThanOrderByVehicleCodeAscChangedAtAsc(
                FROM.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant())).thenReturn(List.of());

        KpiReportDto report = service.report(FROM, FROM, KpiSeason.HIGH);

        assertThat(report.historyComplete()).isFalse();
        assertThat(report.historyAvailableFrom()).isNull();
        assertThat(report.utilizationPercent()).isNull();
        assertThat(report.availabilityPercent()).isNull();
        assertThat(report.tripsPerDay()).isNull();
        assertThat(report.averageRepairHours()).isNull();
    }

    @Test
    void returnsNullRatiosWhenAllVehiclesAreRetiredOrInactive() {
        List<VehicleStatusHistory> events = List.of(
                event("EB-001", null, "RETIRED", "SNAPSHOT", SNAPSHOT_AT),
                event("EB-002", null, "INACTIVE", "SNAPSHOT", SNAPSHOT_AT));
        when(historyRepository.findByChangedAtLessThanOrderByVehicleCodeAscChangedAtAsc(
                FROM.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant())).thenReturn(events);

        KpiReportDto report = service.report(FROM, FROM, KpiSeason.LOW);

        assertThat(report.historyComplete()).isTrue();
        assertThat(report.utilizationPercent()).isNull();
        assertThat(report.availabilityPercent()).isNull();
        assertThat(report.tripsPerDay()).isEqualTo(0.0);
        assertThat(report.averageRepairHours()).isNull();
    }

    @Test
    void countsVehiclesRegisteredDuringTheSelectedPeriod() {
        Instant start = FROM.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant registeredAt = start.plusSeconds(6 * 3600);
        List<VehicleStatusHistory> events = List.of(
                event("EB-001", null, "AVAILABLE", "SNAPSHOT", SNAPSHOT_AT),
                event("EB-002", null, "AVAILABLE", "REGISTERED", registeredAt));
        when(historyRepository.findByChangedAtLessThanOrderByVehicleCodeAscChangedAtAsc(
                FROM.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant())).thenReturn(events);

        KpiReportDto report = service.report(FROM, FROM, KpiSeason.EVENT);

        assertThat(report.historyComplete()).isTrue();
        assertThat(report.availabilityPercent()).isEqualTo(100.0);
        assertThat(report.tripsPerDay()).isEqualTo(0.0);
    }

    @Test
    void rejectsAnInvertedDateRange() {
        assertThatThrownBy(() -> service.report(FROM.plusDays(1), FROM, KpiSeason.CUSTOM))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("on or before");
    }

    @Test
    void rejectsPeriodsLongerThanOneYear() {
        assertThatThrownBy(() -> service.report(FROM, FROM.plusDays(366), KpiSeason.CUSTOM))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("366 days");
    }

    @Test
    void acceptsPeriodExactlyAtTheMaximumLength() {
        LocalDate to = FROM.plusDays(365);
        when(historyRepository.findByChangedAtLessThanOrderByVehicleCodeAscChangedAtAsc(
                to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant())).thenReturn(List.of());

        KpiReportDto report = service.report(FROM, to, KpiSeason.CUSTOM);

        assertThat(report.from()).isEqualTo(FROM);
        assertThat(report.to()).isEqualTo(to);
    }

    private static VehicleStatusHistory event(
            String code, String from, String to, String kind, Instant changedAt) {
        VehicleStatusHistory event = mock(VehicleStatusHistory.class);
        when(event.getVehicleCode()).thenReturn(code);
        if (from != null) {
            when(event.getFromStatus()).thenReturn(from);
        }
        when(event.getToStatus()).thenReturn(to);
        when(event.getEventKind()).thenReturn(kind);
        when(event.getChangedAt()).thenReturn(changedAt);
        return event;
    }
}
