package com.agri.dashboard.service;

import com.agri.dashboard.model.DomesticConsumption;
import com.agri.dashboard.repository.DomesticConsumptionRepository;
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
class DomesticConsumptionServiceTest {

    @Mock
    private DomesticConsumptionRepository repository;

    @InjectMocks
    private DomesticConsumptionService service;

    private DomesticConsumption wheat2022MH;
    private DomesticConsumption wheat2023UP;
    private DomesticConsumption rice2022MH;

    @BeforeEach
    void setUp() {
        wheat2022MH = DomesticConsumption.builder()
                .id(1L).cropName("Wheat").year(2022).consumptionAmount(80.0).region("Maharashtra").build();
        wheat2023UP = DomesticConsumption.builder()
                .id(2L).cropName("Wheat").year(2023).consumptionAmount(90.0).region("Uttar Pradesh").build();
        rice2022MH = DomesticConsumption.builder()
                .id(3L).cropName("Rice").year(2022).consumptionAmount(60.0).region("Maharashtra").build();
    }

    @Nested
    @DisplayName("getAllConsumption()")
    class GetAllConsumption {

        @Test
        @DisplayName("returns all records from repository")
        void returnsAll() {
            when(repository.findAll()).thenReturn(List.of(wheat2022MH, wheat2023UP, rice2022MH));

            List<DomesticConsumption> result = service.getAllConsumption();

            assertThat(result).hasSize(3);
            verify(repository).findAll();
        }

        @Test
        @DisplayName("returns empty list when table is empty")
        void returnsEmpty() {
            when(repository.findAll()).thenReturn(List.of());
            assertThat(service.getAllConsumption()).isEmpty();
        }
    }

    @Nested
    @DisplayName("getConsumptionByCrop()")
    class GetConsumptionByCrop {

        @Test
        @DisplayName("filters correctly by crop name")
        void filtersByCrop() {
            when(repository.findByCropNameIgnoreCase("Wheat"))
                    .thenReturn(List.of(wheat2022MH, wheat2023UP));

            List<DomesticConsumption> result = service.getConsumptionByCrop("Wheat");

            assertThat(result).hasSize(2)
                    .extracting(DomesticConsumption::getCropName)
                    .containsOnly("Wheat");
        }

        @Test
        @DisplayName("delegates with exact string to repository (case handling is repo responsibility)")
        void delegatesExactString() {
            when(repository.findByCropNameIgnoreCase("WHEAT")).thenReturn(List.of(wheat2022MH));
            assertThat(service.getConsumptionByCrop("WHEAT")).hasSize(1);
            verify(repository).findByCropNameIgnoreCase("WHEAT");
        }
    }

    @Nested
    @DisplayName("getConsumptionByYear()")
    class GetConsumptionByYear {

        @Test
        @DisplayName("delegates year filter to repository")
        void filtersByYear() {
            when(repository.findByYear(2022)).thenReturn(List.of(wheat2022MH, rice2022MH));

            List<DomesticConsumption> result = service.getConsumptionByYear(2022);

            assertThat(result).hasSize(2).extracting(DomesticConsumption::getYear).containsOnly(2022);
            verify(repository).findByYear(2022);
        }
    }

    @Nested
    @DisplayName("getConsumptionByRegion()")
    class GetConsumptionByRegion {

        @Test
        @DisplayName("delegates region filter with ordering to repository")
        void filtersByRegion() {
            when(repository.findByRegionIgnoreCaseOrderByYearAsc("Maharashtra"))
                    .thenReturn(List.of(wheat2022MH, rice2022MH));

            List<DomesticConsumption> result = service.getConsumptionByRegion("Maharashtra");

            assertThat(result).hasSize(2)
                    .extracting(DomesticConsumption::getRegion)
                    .containsOnly("Maharashtra");
        }
    }
}
