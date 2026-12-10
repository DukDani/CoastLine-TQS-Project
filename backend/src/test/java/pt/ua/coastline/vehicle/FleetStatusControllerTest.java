package pt.ua.coastline.vehicle;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(FleetStatusController.class)
class FleetStatusControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private FleetStatusService service;

    @Test
    @WithMockUser(roles = "OPERATOR")
    void returnsTheCountsPerHubAndState() throws Exception {
        Map<VehicleStatus, Integer> counts = new EnumMap<>(VehicleStatus.class);
        counts.put(VehicleStatus.AVAILABLE, 3);
        counts.put(VehicleStatus.MAINTENANCE, 1);
        when(service.fleetStatus()).thenReturn(List.of(new HubFleetStatusDto("HUB-CENTRO", "Centro", 25, counts)));

        mvc.perform(get("/api/fleet/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("HUB-CENTRO"))
                .andExpect(jsonPath("$[0].capacity").value(25))
                .andExpect(jsonPath("$[0].vehicles.AVAILABLE").value(3))
                .andExpect(jsonPath("$[0].vehicles.MAINTENANCE").value(1));
    }

    @Test
    @WithMockUser(roles = "TOURIST")
    void touristCannotReadFleetCountsByOperationalState() throws Exception {
        mvc.perform(get("/api/fleet/status")).andExpect(status().isForbidden());
    }
}
