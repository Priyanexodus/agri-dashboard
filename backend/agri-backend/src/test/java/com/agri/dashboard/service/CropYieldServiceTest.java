package com.agri.dashboard.service;

import com.agri.dashboard.model.CropYield;
import com.agri.dashboard.repository.CropYieldRepository;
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

/**
 * Pure unit tests for {@link CropYieldService}.
 * No Spring context — fast, isolated, uses Mockito.
 */
@ExtendWith(MockitoExtension.class)
class CropYieldServiceTest {

    @Mock
    private CropYieldRepository repository;

    @InjectMocks
    private CropYieldService service;

    private CropYield sugarcaneMH;
    private CropYield sugarcaneUP;
    private CropYield riceMH;

    @BeforeEach
    void setUp() {
        sugarcaneMH = CropYield.builder()
                .id(1L).cropName("Sugarcane").year(2022).yieldAmount(300.5).region("Maharashtra").build();
        sugarcaneUP = CropYield.builder()
                .id(2L).cropName("Sugarcane").year(2023).yieldAmount(280.0).region("Uttar Pradesh").build();
        riceMH = CropYield.builder()
                .id(3L).cropName("Rice").year(2022).yieldAmount(150.0).region("Maharashtra").build();
    }

    @Nested
    @DisplayName("getAllYields()")
    class GetAllYields {

        @Test
        @DisplayName("delegates to repository.findAll() and returns all records")
        void returnsAllRecords() {
            when(repository.findAll()).thenReturn(List.of(sugarcaneMH, sugarcaneUP, riceMH));

            List<CropYield> result = service.getAllYields();

            assertThat(result).hasSize(3).containsExactly(sugarcaneMH, sugarcaneUP, riceMH);
            verify(repository, times(1)).findAll();
        }

        @Test
        @DisplayName("returns empty list when no records exist")
        void returnsEmptyList() {
            when(repository.findAll()).thenReturn(List.of());

            assertThat(service.getAllYields()).isEmpty();
        }
    }

    @Nested
    @DisplayName("getYieldsByCrop()")
    class GetYieldsByCrop {

        @Test
        @DisplayName("passes crop name to repository and returns matching records")
        void filtersByCrop() {
            when(repository.findByCropNameIgnoreCase("Sugarcane"))
                    .thenReturn(List.of(sugarcaneMH, sugarcaneUP));

            List<CropYield> result = service.getYieldsByCrop("Sugarcane");

            assertThat(result).hasSize(2)
                    .extracting(CropYield::getCropName)
                    .containsOnly("Sugarcane");
            verify(repository).findByCropNameIgnoreCase("Sugarcane");
        }

        @Test
        @DisplayName("returns empty list when crop name not found")
        void returnsEmptyWhenNotFound() {
            when(repository.findByCropNameIgnoreCase("corn")).thenReturn(List.of());

            assertThat(service.getYieldsByCrop("corn")).isEmpty();
        }
    }

    @Nested
    @DisplayName("getYieldsByYear()")
    class GetYieldsByYear {

        @Test
        @DisplayName("delegates to repository.findByYear() with correct year")
        void filtersByYear() {
            when(repository.findByYear(2022)).thenReturn(List.of(sugarcaneMH, riceMH));

            List<CropYield> result = service.getYieldsByYear(2022);

            assertThat(result).hasSize(2)
                    .extracting(CropYield::getYear)
                    .containsOnly(2022);
            verify(repository).findByYear(2022);
        }
    }

    @Nested
    @DisplayName("getYieldsByRegion()")
    class GetYieldsByRegion {

        @Test
        @DisplayName("delegates to ordered repository method and preserves order")
        void filtersByRegion() {
            when(repository.findByRegionIgnoreCaseOrderByYearAsc("Maharashtra"))
                    .thenReturn(List.of(sugarcaneMH, riceMH));

            List<CropYield> result = service.getYieldsByRegion("Maharashtra");

            assertThat(result).hasSize(2)
                    .extracting(CropYield::getRegion)
                    .containsOnly("Maharashtra");
            verify(repository).findByRegionIgnoreCaseOrderByYearAsc("Maharashtra");
        }
    }

    @Test
    @DisplayName("no extra repository calls are made beyond what is expected")
    void noUnexpectedRepositoryInteractions() {
        when(repository.findAll()).thenReturn(List.of());
        service.getAllYields();
        verifyNoMoreInteractions(repository);
    }
}
