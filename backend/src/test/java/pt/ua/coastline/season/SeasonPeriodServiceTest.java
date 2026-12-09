package pt.ua.coastline.season;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

/** US4.1 and BR8: the manager edits the season calendar, and no two periods may share a day. */
@ExtendWith(MockitoExtension.class)
class SeasonPeriodServiceTest {

    private static final LocalDate JUNE_15 = LocalDate.parse("2028-06-15");
    private static final LocalDate SEPT_15 = LocalDate.parse("2028-09-15");

    @Mock
    private SeasonPeriodRepository periods;

    @InjectMocks
    private SeasonPeriodService service;

    private static SeasonPeriodRequest summer() {
        return new SeasonPeriodRequest(Season.HIGH, JUNE_15, SEPT_15, "Summer 2028");
    }

    private static SeasonPeriod stored(long id, Season season, String from, String to, String name) {
        SeasonPeriod period = new SeasonPeriod(season, LocalDate.parse(from), LocalDate.parse(to), name);
        ReflectionTestUtils.setField(period, "id", id);
        return period;
    }

    @Test
    void addsAPeriodThatOverlapsNoOther() {
        when(periods.findOverlapping(JUNE_15, SEPT_15)).thenReturn(List.of());
        when(periods.saveAndFlush(any(SeasonPeriod.class))).thenAnswer(call -> {
            SeasonPeriod period = call.getArgument(0);
            ReflectionTestUtils.setField(period, "id", 7L);
            return period;
        });

        SeasonPeriodDto created = service.create(summer());

        assertThat(created).isEqualTo(new SeasonPeriodDto(7L, Season.HIGH, JUNE_15, SEPT_15, "Summer 2028"));
    }

    @Test
    void aOneDayPeriodIsAllowed() {
        SeasonPeriodRequest festival = new SeasonPeriodRequest(Season.EVENT, JUNE_15, JUNE_15, "Festival");
        when(periods.findOverlapping(JUNE_15, JUNE_15)).thenReturn(List.of());
        when(periods.saveAndFlush(any(SeasonPeriod.class))).thenAnswer(call -> call.getArgument(0));

        assertThat(service.create(festival).startsOn()).isEqualTo(JUNE_15);
    }

    @Test
    void refusesAPeriodThatEndsBeforeItStarts() {
        SeasonPeriodRequest backwards = new SeasonPeriodRequest(Season.HIGH, SEPT_15, JUNE_15, "Backwards");

        assertThatThrownBy(() -> service.create(backwards)).isInstanceOf(InvalidSeasonPeriodException.class);
        verify(periods, never()).saveAndFlush(any());
    }

    @Test
    void refusesAPeriodThatSharesADayWithAnotherAndNamesIt() {
        when(periods.findOverlapping(JUNE_15, SEPT_15))
                .thenReturn(List.of(stored(3L, Season.EVENT, "2028-09-15", "2028-09-17", "Festival 2028")));

        assertThatThrownBy(() -> service.create(summer()))
                .isInstanceOf(SeasonPeriodOverlapException.class)
                .hasMessageContaining("Festival 2028 (2028-09-15 to 2028-09-17)");
        verify(periods, never()).saveAndFlush(any());
    }

    @Test
    void whenTheDatabaseRefusesAConcurrentOverlapItIsStillAnOverlap() {
        when(periods.findOverlapping(JUNE_15, SEPT_15)).thenReturn(List.of());
        when(periods.saveAndFlush(any(SeasonPeriod.class))).thenThrow(new DataIntegrityViolationException("exclusion"));

        assertThatThrownBy(() -> service.create(summer())).isInstanceOf(SeasonPeriodOverlapException.class);
    }

    @Test
    void changingAPeriodMayKeepItsOwnDays() {
        SeasonPeriod period = stored(5L, Season.MID, "2028-06-15", "2028-08-31", "Early summer");
        when(periods.findById(5L)).thenReturn(Optional.of(period));
        when(periods.findOverlapping(JUNE_15, SEPT_15)).thenReturn(List.of(period));
        when(periods.saveAndFlush(period)).thenReturn(period);

        SeasonPeriodDto changed = service.update(5L, summer());

        assertThat(changed).isEqualTo(new SeasonPeriodDto(5L, Season.HIGH, JUNE_15, SEPT_15, "Summer 2028"));
    }

    @Test
    void changingAPeriodOntoAnotherIsRefusedAndLeavesItAsItWas() {
        SeasonPeriod period = stored(5L, Season.MID, "2028-04-01", "2028-06-14", "Spring 2028");
        SeasonPeriod summer = stored(6L, Season.HIGH, "2028-06-15", "2028-09-15", "Summer 2028");
        when(periods.findById(5L)).thenReturn(Optional.of(period));
        when(periods.findOverlapping(JUNE_15, SEPT_15)).thenReturn(List.of(period, summer));

        assertThatThrownBy(() -> service.update(5L, summer()))
                .isInstanceOf(SeasonPeriodOverlapException.class)
                .hasMessageContaining("Summer 2028");
        assertThat(period.getName()).isEqualTo("Spring 2028");
    }

    @Test
    void changingOrRemovingAMissingPeriodIsNotFound() {
        when(periods.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, summer())).isInstanceOf(SeasonPeriodNotFoundException.class);
        assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(SeasonPeriodNotFoundException.class);
    }

    @Test
    void removesAPeriod() {
        SeasonPeriod period = stored(5L, Season.HIGH, "2028-06-15", "2028-09-15", "Summer 2028");
        when(periods.findById(5L)).thenReturn(Optional.of(period));

        service.delete(5L);

        verify(periods).delete(period);
    }

    @Test
    void listsThePeriodsEarliestFirst() {
        when(periods.findAllByOrderByStartsOnAsc()).thenReturn(List.of(
                stored(1L, Season.MID, "2028-04-01", "2028-06-14", "Spring 2028"),
                stored(2L, Season.HIGH, "2028-06-15", "2028-09-15", "Summer 2028")));

        assertThat(service.list()).extracting(SeasonPeriodDto::name).containsExactly("Spring 2028", "Summer 2028");
    }
}
