package pt.ua.coastline.hub;

import lombok.RequiredArgsConstructor;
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
        Hub hub = repository.save(new Hub(
                request.code(), request.name(), request.latitude(), request.longitude(), request.capacity()));
        return HubDto.from(hub);
    }
}
