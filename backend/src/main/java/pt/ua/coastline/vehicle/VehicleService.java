package pt.ua.coastline.vehicle;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository repository;

    @Transactional(readOnly = true)
    public List<VehicleDto> listVehicles() {
        return repository.findAllByOrderByCodeAsc().stream().map(VehicleDto::from).toList();
    }
}
