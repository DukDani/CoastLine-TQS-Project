package pt.ua.coastline.hub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class HubServiceTest {

    @Mock
    private HubRepository repository;

    private HubService service;

    @BeforeEach
    void setUp() {
        service = new HubService(repository);
    }

    @Test
    void listsEveryHubWithItsZone() {
        when(repository.findAllByOrderByCodeAsc()).thenReturn(List.of(
                new Hub("HUB-CENTRO", "Centro", 40.64, -8.65, 25, "OLD-TOWN"),
                new Hub("HUB-ESTACAO", "Estacao", 40.64, -8.64, 20)));

        assertThat(service.list()).containsExactly(
                new HubDto("HUB-CENTRO", "Centro", 40.64, -8.65, 25, "OLD-TOWN"),
                new HubDto("HUB-ESTACAO", "Estacao", 40.64, -8.64, 20, null));
    }

    @Test
    void registersANewHub() {
        when(repository.existsByCode("HUB-NOVO")).thenReturn(false);
        when(repository.saveAndFlush(any(Hub.class))).thenAnswer(invocation -> invocation.getArgument(0));

        HubDto result = service.register(new HubRequest("HUB-NOVO", "Hub Novo", 40.64, -8.65, 20));

        assertThat(result).isEqualTo(new HubDto("HUB-NOVO", "Hub Novo", 40.64, -8.65, 20, null));
    }

    @Test
    void refusesADuplicateCodeWithoutSaving() {
        when(repository.existsByCode("HUB-CENTRO")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new HubRequest("HUB-CENTRO", "Outro", 40.0, -8.0, 10)))
                .isInstanceOf(DuplicateHubException.class)
                .hasMessageContaining("HUB-CENTRO");
        verify(repository, never()).saveAndFlush(any(Hub.class));
    }

    @Test
    void aConcurrentDuplicateCaughtByTheDatabaseIsAlsoADuplicate() {
        when(repository.existsByCode("HUB-NOVO")).thenReturn(false);
        when(repository.saveAndFlush(any(Hub.class))).thenThrow(new DataIntegrityViolationException("uk_hub_code"));

        assertThatThrownBy(() -> service.register(new HubRequest("HUB-NOVO", "Hub Novo", 40.64, -8.65, 20)))
                .isInstanceOf(DuplicateHubException.class)
                .hasMessageContaining("HUB-NOVO");
    }
}
