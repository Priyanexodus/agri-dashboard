package com.agri.dashboard.controller;

import com.agri.dashboard.model.CropYield;
import com.agri.dashboard.model.DomesticConsumption;
import com.agri.dashboard.model.EthanolTarget;
import com.agri.dashboard.service.CropYieldService;
import com.agri.dashboard.service.DomesticConsumptionService;
import com.agri.dashboard.service.EthanolTargetService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Slice test for {@link AgriController} — only the web layer is loaded.
 * All three service beans are replaced with Mockito mocks.
 * These tests run without a Spring Data / DB context, making them very fast.
 */
@WebMvcTest(AgriController.class)
class AgriControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CropYieldService cropYieldService;

    @MockBean
    private DomesticConsumptionService consumptionService;

    @MockBean
    private EthanolTargetService ethanolTargetService;

    // ──────────────────────────── /api/health ─────────────────────────────────

    @Nested
    @DisplayName("GET /api/health")
    class HealthEndpoint {

        @Test
        @DisplayName("returns 200 OK with status UP JSON body")
        void returns200WithStatusUp() throws Exception {
            // The health endpoint returns a raw String → Spring uses text/plain.
            // We validate the JSON value by string containment.
            mockMvc.perform(get("/api/health"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("\"status\":\"UP\"")));
        }

        @Test
        @DisplayName("does NOT invoke any service for health check")
        void doesNotInvokeServices() throws Exception {
            mockMvc.perform(get("/api/health")).andExpect(status().isOk());
            verifyNoInteractions(cropYieldService, consumptionService, ethanolTargetService);
        }
    }

    // ──────────────────────────── /api/yields ─────────────────────────────────

    @Nested
    @DisplayName("GET /api/yields")
    class YieldsEndpoint {

        private final CropYield sugarcane = CropYield.builder()
                .id(1L).cropName("Sugarcane").year(2022).yieldAmount(300.5).region("Maharashtra").build();

        private final CropYield rice = CropYield.builder()
                .id(2L).cropName("Rice").year(2022).yieldAmount(150.0).region("Maharashtra").build();

        @Test
        @DisplayName("no params → calls getAllYields() and returns JSON array")
        void noParamsCallsGetAll() throws Exception {
            when(cropYieldService.getAllYields()).thenReturn(List.of(sugarcane, rice));

            mockMvc.perform(get("/api/yields"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[0].cropName").value("Sugarcane"))
                    .andExpect(jsonPath("$[0].yieldAmount").value(300.5))
                    .andExpect(jsonPath("$[0].region").value("Maharashtra"))
                    .andExpect(jsonPath("$[1].cropName").value("Rice"));

            verify(cropYieldService).getAllYields();
            verifyNoMoreInteractions(cropYieldService);
        }

        @Test
        @DisplayName("?crop=Sugarcane → calls getYieldsByCrop() not getAllYields()")
        void cropParamRoutesToByCrop() throws Exception {
            when(cropYieldService.getYieldsByCrop("Sugarcane")).thenReturn(List.of(sugarcane));

            mockMvc.perform(get("/api/yields").param("crop", "Sugarcane"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].cropName").value("Sugarcane"));

            verify(cropYieldService).getYieldsByCrop("Sugarcane");
            verify(cropYieldService, never()).getAllYields();
        }

        @Test
        @DisplayName("?year=2022 → calls getYieldsByYear()")
        void yearParamRoutesToByYear() throws Exception {
            when(cropYieldService.getYieldsByYear(2022)).thenReturn(List.of(sugarcane, rice));

            mockMvc.perform(get("/api/yields").param("year", "2022"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)));

            verify(cropYieldService).getYieldsByYear(2022);
        }

        @Test
        @DisplayName("?region=Maharashtra → calls getYieldsByRegion()")
        void regionParamRoutesToByRegion() throws Exception {
            when(cropYieldService.getYieldsByRegion("Maharashtra")).thenReturn(List.of(sugarcane, rice));

            mockMvc.perform(get("/api/yields").param("region", "Maharashtra"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)));

            verify(cropYieldService).getYieldsByRegion("Maharashtra");
        }

        @Test
        @DisplayName("returns empty JSON array when service returns no results")
        void emptyArrayWhenNoResults() throws Exception {
            when(cropYieldService.getYieldsByCrop("Unknown")).thenReturn(List.of());

            mockMvc.perform(get("/api/yields").param("crop", "Unknown"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        @DisplayName("crop param takes priority over year when both supplied")
        void cropTakesPriorityOverYear() throws Exception {
            when(cropYieldService.getYieldsByCrop("Rice")).thenReturn(List.of(rice));

            mockMvc.perform(get("/api/yields").param("crop", "Rice").param("year", "2022"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].cropName").value("Rice"));

            verify(cropYieldService).getYieldsByCrop("Rice");
            verify(cropYieldService, never()).getYieldsByYear(any());
        }
    }

    // ───────────────────────── /api/consumption ───────────────────────────────

    @Nested
    @DisplayName("GET /api/consumption")
    class ConsumptionEndpoint {

        private final DomesticConsumption wheat = DomesticConsumption.builder()
                .id(1L).cropName("Wheat").year(2023).consumptionAmount(90.0).region("Punjab").build();

        @Test
        @DisplayName("no params → calls getAllConsumption()")
        void noParamsReturnsAll() throws Exception {
            when(consumptionService.getAllConsumption()).thenReturn(List.of(wheat));

            mockMvc.perform(get("/api/consumption"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].cropName").value("Wheat"))
                    .andExpect(jsonPath("$[0].consumptionAmount").value(90.0));

            verify(consumptionService).getAllConsumption();
        }

        @Test
        @DisplayName("?crop=Wheat → calls getConsumptionByCrop()")
        void cropParamRoutes() throws Exception {
            when(consumptionService.getConsumptionByCrop("Wheat")).thenReturn(List.of(wheat));

            mockMvc.perform(get("/api/consumption").param("crop", "Wheat"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)));

            verify(consumptionService).getConsumptionByCrop("Wheat");
        }

        @Test
        @DisplayName("?year=2023 → calls getConsumptionByYear()")
        void yearParamRoutes() throws Exception {
            when(consumptionService.getConsumptionByYear(2023)).thenReturn(List.of(wheat));

            mockMvc.perform(get("/api/consumption").param("year", "2023"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].year").value(2023));

            verify(consumptionService).getConsumptionByYear(2023);
        }

        @Test
        @DisplayName("?region=Punjab → calls getConsumptionByRegion()")
        void regionParamRoutes() throws Exception {
            when(consumptionService.getConsumptionByRegion("Punjab")).thenReturn(List.of(wheat));

            mockMvc.perform(get("/api/consumption").param("region", "Punjab"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].region").value("Punjab"));

            verify(consumptionService).getConsumptionByRegion("Punjab");
        }
    }

    // ─────────────────────── /api/ethanol-targets ─────────────────────────────

    @Nested
    @DisplayName("GET /api/ethanol-targets")
    class EthanolTargetsEndpoint {

        private final EthanolTarget t2022 = EthanolTarget.builder()
                .id(1L).year(2022).targetBlendingPercentage(12.0).achievedBlendingPercentage(10.0).build();

        private final EthanolTarget t2023 = EthanolTarget.builder()
                .id(2L).year(2023).targetBlendingPercentage(20.0).achievedBlendingPercentage(15.0).build();

        @Test
        @DisplayName("no params → calls getAllTargets()")
        void noParamsReturnsAll() throws Exception {
            when(ethanolTargetService.getAllTargets()).thenReturn(List.of(t2022, t2023));

            mockMvc.perform(get("/api/ethanol-targets"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[0].year").value(2022))
                    .andExpect(jsonPath("$[0].targetBlendingPercentage").value(12.0))
                    .andExpect(jsonPath("$[1].achievedBlendingPercentage").value(15.0));

            verify(ethanolTargetService).getAllTargets();
        }

        @Test
        @DisplayName("?fromYear=2022&toYear=2023 → calls getTargetsByYearRange()")
        void yearRangeRoutes() throws Exception {
            when(ethanolTargetService.getTargetsByYearRange(2022, 2023))
                    .thenReturn(List.of(t2022, t2023));

            mockMvc.perform(get("/api/ethanol-targets")
                            .param("fromYear", "2022")
                            .param("toYear", "2023"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)));

            verify(ethanolTargetService).getTargetsByYearRange(2022, 2023);
            verify(ethanolTargetService, never()).getAllTargets();
        }

        @Test
        @DisplayName("only fromYear without toYear → falls back to getAllTargets()")
        void onlyFromYearFallsBack() throws Exception {
            when(ethanolTargetService.getAllTargets()).thenReturn(List.of(t2022, t2023));

            mockMvc.perform(get("/api/ethanol-targets").param("fromYear", "2022"))
                    .andExpect(status().isOk());

            verify(ethanolTargetService).getAllTargets();
            verify(ethanolTargetService, never()).getTargetsByYearRange(any(), any());
        }

        @Test
        @DisplayName("returns empty array when range matches nothing")
        void emptyRangeResult() throws Exception {
            when(ethanolTargetService.getTargetsByYearRange(2030, 2035)).thenReturn(List.of());

            mockMvc.perform(get("/api/ethanol-targets")
                            .param("fromYear", "2030")
                            .param("toYear", "2035"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }
    }
}
