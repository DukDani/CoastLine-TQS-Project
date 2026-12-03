package pt.ua.coastline.hub;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US5.1: registers hubs. A hub code is unique. */
@Service
@RequiredArgsConstructor
public class HubService {

    private final HubRepository repository;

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
