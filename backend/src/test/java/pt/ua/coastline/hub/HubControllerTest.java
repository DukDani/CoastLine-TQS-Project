package pt.ua.coastline.hub;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HubController.class)
class HubControllerTest {

    private static final String VALID_BODY =
            "{\"code\":\"HUB-NOVO\",\"name\":\"Hub Novo\",\"latitude\":40.64,\"longitude\":-8.65,\"capacity\":20}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private HubService service;

    @Test
    void registersAHub() throws Exception {
        when(service.register(any(HubRequest.class)))
                .thenReturn(new HubDto("HUB-NOVO", "Hub Novo", 40.64, -8.65, 20));

        mvc.perform(post("/api/hubs").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("HUB-NOVO"))
                .andExpect(jsonPath("$.capacity").value(20));
    }

    @Test
    void duplicateCodeIsAConflict() throws Exception {
        when(service.register(any(HubRequest.class))).thenThrow(new DuplicateHubException("HUB-NOVO"));

        mvc.perform(post("/api/hubs").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Hub HUB-NOVO already exists"));
    }

    @Test
    void blankCodeIsABadRequest() throws Exception {
        mvc.perform(post("/api/hubs").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"\",\"name\":\"Hub\",\"latitude\":40.64,\"longitude\":-8.65,\"capacity\":20}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void zeroCapacityIsABadRequest() throws Exception {
        mvc.perform(post("/api/hubs").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"HUB-X\",\"name\":\"Hub\",\"latitude\":40.64,\"longitude\":-8.65,\"capacity\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void latitudeOutOfRangeIsABadRequest() throws Exception {
        mvc.perform(post("/api/hubs").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"HUB-X\",\"name\":\"Hub\",\"latitude\":91,\"longitude\":-8.65,\"capacity\":20}"))
                .andExpect(status().isBadRequest());
    }
}
