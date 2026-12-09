package pt.ua.coastline.season;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US4.1: the municipality manager defines the season calendar. BR8: periods cannot overlap, so every date belongs to
 * exactly one season; a date outside every period is LOW, so gaps are allowed.
 */
@Service
@RequiredArgsConstructor
public class SeasonPeriodService {

    private final SeasonPeriodRepository periods;

    @Transactional(readOnly = true)
    public List<SeasonPeriodDto> list() {
        return periods.findAllByOrderByStartsOnAsc().stream().map(SeasonPeriodDto::from).toList();
    }

    @Transactional
    public SeasonPeriodDto create(SeasonPeriodRequest request) {
        checkDates(request);
        refuseOverlap(request, null);
        return save(new SeasonPeriod(request.season(), request.startsOn(), request.endsOn(), request.name()));
    }

    @Transactional
    public SeasonPeriodDto update(long id, SeasonPeriodRequest request) {
        SeasonPeriod period = periods.findById(id).orElseThrow(() -> new SeasonPeriodNotFoundException(id));
        checkDates(request);
        refuseOverlap(request, id);
        period.change(request.season(), request.startsOn(), request.endsOn(), request.name());
        return save(period);
    }

    @Transactional
    public void delete(long id) {
        SeasonPeriod period = periods.findById(id).orElseThrow(() -> new SeasonPeriodNotFoundException(id));
        periods.delete(period);
    }

    private static void checkDates(SeasonPeriodRequest request) {
        if (request.endsOn().isBefore(request.startsOn())) {
            throw new InvalidSeasonPeriodException("The last day of a period cannot be before its first day");
        }
    }

    private void refuseOverlap(SeasonPeriodRequest request, Long ignoredId) {
        periods.findOverlapping(request.startsOn(), request.endsOn()).stream()
                .filter(other -> !other.getId().equals(ignoredId))
                .findFirst()
                .ifPresent(other -> {
                    throw new SeasonPeriodOverlapException(other);
                });
    }

    private SeasonPeriodDto save(SeasonPeriod period) {
        try {
            // saveAndFlush so the no-overlap constraint (V15) fails here, inside this try, and not at commit
            return SeasonPeriodDto.from(periods.saveAndFlush(period));
        } catch (DataIntegrityViolationException e) {
            throw new SeasonPeriodOverlapException();
        }
    }
}
