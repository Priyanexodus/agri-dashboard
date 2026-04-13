package com.agri.dashboard.service;

import com.agri.dashboard.model.EthanolTarget;
import com.agri.dashboard.repository.EthanolTargetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EthanolTargetServiceTest {

    @Mock
    private EthanolTargetRepository repository;

    @InjectMocks
    private EthanolTargetService service;

    private EthanolTarget target2021;
    private EthanolTarget target2022;
    private EthanolTarget target2023;

    @BeforeEach
    void setUp() {
        target2021 = EthanolTarget.builder().id(1L).year(2021)
                .targetBlendingPercentage(10.0).achievedBlendingPercentage(8.5).build();
        target2022 = EthanolTarget.builder().id(2L).year(2022)
                .targetBlendingPercentage(12.0).achievedBlendingPercentage(10.0).build();
        target2023 = EthanolTarget.builder().id(3L).year(2023)
                .targetBlendingPercentage(20.0).achievedBlendingPercentage(15.0).build();
    }

    @Nested
    @DisplayName("getAllTargets()")
    class GetAllTargets {

        @Test
        @DisplayName("returns every target from the repository")
        void returnsAll() {
            when(repository.findAll()).thenReturn(List.of(target2021, target2022, target2023));

            List<EthanolTarget> result = service.getAllTargets();

            assertThat(result).hasSize(3);
            verify(repository).findAll();
        }

        @Test
        @DisplayName("returns empty list when no targets seeded")
        void returnsEmpty() {
            when(repository.findAll()).thenReturn(List.of());
            assertThat(service.getAllTargets()).isEmpty();
        }
    }

    @Nested
    @DisplayName("getTargetsByYearRange()")
    class GetTargetsByYearRange {

        @Test
        @DisplayName("delegates year range to repository and respects order")
        void returnsRangeInOrder() {
            when(repository.findByYearBetweenOrderByYearAsc(2021, 2022))
                    .thenReturn(List.of(target2021, target2022));

            List<EthanolTarget> result = service.getTargetsByYearRange(2021, 2022);

            assertThat(result).hasSize(2);
            assertThat(result.get(0).getYear()).isEqualTo(2021);
            assertThat(result.get(1).getYear()).isEqualTo(2022);
            verify(repository).findByYearBetweenOrderByYearAsc(2021, 2022);
        }

        @Test
        @DisplayName("returns empty when no targets fall in range")
        void returnsEmptyWhenOutOfRange() {
            when(repository.findByYearBetweenOrderByYearAsc(2030, 2035)).thenReturn(List.of());

            assertThat(service.getTargetsByYearRange(2030, 2035)).isEmpty();
        }

        @Test
        @DisplayName("returns single element when fromYear equals toYear")
        void singleYearRange() {
            when(repository.findByYearBetweenOrderByYearAsc(2023, 2023))
                    .thenReturn(List.of(target2023));

            List<EthanolTarget> result = service.getTargetsByYearRange(2023, 2023);

            assertThat(result).hasSize(1).first()
                    .extracting(EthanolTarget::getYear).isEqualTo(2023);
        }

        @Test
        @DisplayName("verifies achievedBlendingPercentage is correctly propagated")
        void blendingPercentageIntegrity() {
            when(repository.findByYearBetweenOrderByYearAsc(2023, 2023))
                    .thenReturn(List.of(target2023));

            EthanolTarget t = service.getTargetsByYearRange(2023, 2023).get(0);

            assertThat(t.getTargetBlendingPercentage()).isEqualTo(20.0);
            assertThat(t.getAchievedBlendingPercentage()).isEqualTo(15.0);
        }
    }
}
