package pt.ua.coastline.vehicle;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(VehicleAvailabilityController.class)
class VehicleAvailabilityControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private VehicleAvailabilityService service;

    @Test
    void passesHubAndTypeToTheService() throws Exception {
        when(service.findAvailable("HUB-CENTRO", VehicleType.E_BIKE)).thenReturn(List.of(
                new ReservableVehicleDto("EB-001", VehicleType.E_BIKE, "HUB-CENTRO")));

        mvc.perform(get("/api/vehicles/available").param("hub", "HUB-CENTRO").param("type", "E_BIKE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].code").value("EB-001"))
                .andExpect(jsonPath("$[0].type").value("E_BIKE"))
                .andExpect(jsonPath("$[0].hubCode").value("HUB-CENTRO"))
                .andExpect(jsonPath("$[0].status").doesNotExist())
                .andExpect(jsonPath("$[0].fault").doesNotExist())
                .andExpect(jsonPath("$[0].batteryLevel").doesNotExist())
                .andExpect(jsonPath("$[0].lastTelemetryAt").doesNotExist());
    }

    @Test
    void filtersAreOptional() throws Exception {
        when(service.findAvailable(null, null)).thenReturn(List.of());

        mvc.perform(get("/api/vehicles/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void unknownVehicleTypeIsABadRequest() throws Exception {
        mvc.perform(get("/api/vehicles/available").param("type", "SKATEBOARD"))
                .andExpect(status().isBadRequest());
    }
}
