package pt.ua.coastline.kpi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class KpiControllerTest {

    @Mock
    private KpiService service;

    private KpiController controller;

    @BeforeEach
    void setUp() {
        controller = new KpiController(service);
    }

    @Test
    void delegatesRequestedPeriodAndSeasonToTheService() {
        LocalDate from = LocalDate.parse("2026-06-15");
        LocalDate to = LocalDate.parse("2026-09-15");
        KpiReportDto expected = new KpiReportDto(
                from, to, KpiSeason.HIGH, 20.0, 80.0, 97, 1.0, 2.5, true, null, null);
        when(service.report(from, to, KpiSeason.HIGH)).thenReturn(expected);

        KpiReportDto result = controller.report(from, to, KpiSeason.HIGH);

        assertThat(result).isSameAs(expected);
        verify(service).report(from, to, KpiSeason.HIGH);
    }

    @Test
    void usesCustomSeasonWhenNoSeasonIsProvided() {
        LocalDate from = LocalDate.parse("2026-06-15");
        LocalDate to = LocalDate.parse("2026-06-15");
        KpiReportDto expected = new KpiReportDto(
                from, to, KpiSeason.CUSTOM, null, null, 97, null, null, false, null, null);
        when(service.report(from, to, KpiSeason.CUSTOM)).thenReturn(expected);

        KpiReportDto result = controller.report(from, to, KpiSeason.CUSTOM);

        assertThat(result.season()).isEqualTo(KpiSeason.CUSTOM);
        verify(service).report(from, to, KpiSeason.CUSTOM);
    }
}
