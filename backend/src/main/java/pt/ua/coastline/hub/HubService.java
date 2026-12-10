package pt.ua.coastline.hub;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US5.1: registers and lists hubs. A hub code is unique. */
@Service
@RequiredArgsConstructor
public class HubService {

    private final HubRepository repository;

    /** Every hub by code, with its zone (US4.1: the manager picks hubs to put into zones). */
    @Transactional(readOnly = true)
    public List<HubDto> list() {
        return repository.findAllByOrderByCodeAsc().stream().map(HubDto::from).toList();
    }

    @Transactional
    public HubDto register(HubRequest request) {
        if (repository.existsByCode(request.code())) {
            throw new DuplicateHubException(request.code());
        }
        try {
            // saveAndFlush so the UNIQUE violation surfaces here and not at commit, outside this try
            Hub hub = repository.saveAndFlush(new Hub(
                    request.code(), request.name(), request.latitude(), request.longitude(), request.capacity()));
            return HubDto.from(hub);
        } catch (DataIntegrityViolationException e) {
            // two concurrent requests with the same code both passed existsByCode: the database decides
            throw new DuplicateHubException(request.code());
        }
    }
}
