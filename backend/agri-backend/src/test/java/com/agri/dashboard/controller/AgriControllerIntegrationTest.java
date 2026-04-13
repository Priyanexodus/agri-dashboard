package com.agri.dashboard.controller;

import com.agri.dashboard.model.CropYield;
import com.agri.dashboard.model.DomesticConsumption;
import com.agri.dashboard.model.EthanolTarget;
import com.agri.dashboard.repository.CropYieldRepository;
import com.agri.dashboard.repository.DomesticConsumptionRepository;
import com.agri.dashboard.repository.EthanolTargetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Full-stack integration tests for {@link AgriController}.
 *
 * Boots the complete Spring context against H2 in-memory.
 * Real repositories are used — data is seeded in {@code @BeforeEach}.
 * Exercises every routing branch, query-param combination, and important
 * response-body field values so that regressions are caught immediately.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class AgriControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CropYieldRepository yieldRepo;

    @Autowired
    private DomesticConsumptionRepository consumptionRepo;

    @Autowired
    private EthanolTargetRepository ethanolRepo;

    @BeforeEach
    void seedDatabase() {
        yieldRepo.deleteAll();
        consumptionRepo.deleteAll();
        ethanolRepo.deleteAll();

        yieldRepo.save(CropYield.builder().cropName("Sugarcane").year(2021).yieldAmount(290.0).region("Maharashtra").build());
        yieldRepo.save(CropYield.builder().cropName("Sugarcane").year(2022).yieldAmount(310.0).region("Maharashtra").build());
        yieldRepo.save(CropYield.builder().cropName("Rice").year(2022).yieldAmount(150.0).region("Uttar Pradesh").build());

        consumptionRepo.save(DomesticConsumption.builder().cropName("Wheat").year(2021).consumptionAmount(70.0).region("Punjab").build());
        consumptionRepo.save(DomesticConsumption.builder().cropName("Wheat").year(2022).consumptionAmount(75.0).region("Punjab").build());
        consumptionRepo.save(DomesticConsumption.builder().cropName("Rice").year(2022).consumptionAmount(50.0).region("Uttar Pradesh").build());

        ethanolRepo.save(EthanolTarget.builder().year(2021).targetBlendingPercentage(10.0).achievedBlendingPercentage(8.5).build());
        ethanolRepo.save(EthanolTarget.builder().year(2022).targetBlendingPercentage(12.0).achievedBlendingPercentage(10.0).build());
        ethanolRepo.save(EthanolTarget.builder().year(2023).targetBlendingPercentage(20.0).achievedBlendingPercentage(15.0).build());
    }

    // ─────────────────────────── /api/health ──────────────────────────────────

    @Nested
    @DisplayName("GET /api/health")
    class Health {

        @Test
        @DisplayName("returns 200 OK")
        void returns200() throws Exception {
            mockMvc.perform(get("/api/health"))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("response body contains status=UP")
        void responseContainsStatusUp() throws Exception {
            // Health endpoint returns a raw String → Spring uses text/plain, not application/json.
            mockMvc.perform(get("/api/health"))
                    .andExpect(content().string(containsString("\"status\":\"UP\"")));
        }
    }

    // ─────────────────────────── /api/yields ──────────────────────────────────

    @Nested
    @DisplayName("GET /api/yields")
    class Yields {

        @Test
        @DisplayName("no params — returns all 3 seeded records")
        void allYields() throws Exception {
            mockMvc.perform(get("/api/yields"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$", hasSize(3)));
        }

        @Test
        @DisplayName("?crop=Sugarcane — returns 2 sugarcane records")
        void filterByCrop() throws Exception {
            mockMvc.perform(get("/api/yields").param("crop", "Sugarcane"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[*].cropName", everyItem(equalTo("Sugarcane"))));
        }

        @Test
        @DisplayName("?crop filter is case-insensitive")
        void cropFilterCaseInsensitive() throws Exception {
            mockMvc.perform(get("/api/yields").param("crop", "sugarcane"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)));
        }

        @Test
        @DisplayName("?year=2022 — returns 2 records from 2022")
        void filterByYear() throws Exception {
            mockMvc.perform(get("/api/yields").param("year", "2022"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[*].year", everyItem(equalTo(2022))));
        }

        @Test
        @DisplayName("?region=Maharashtra — returns 2 Maharashtra records")
        void filterByRegion() throws Exception {
            mockMvc.perform(get("/api/yields").param("region", "Maharashtra"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[*].region", everyItem(equalTo("Maharashtra"))));
        }

        @Test
        @DisplayName("?crop=Rice — returns 1 rice record with correct yieldAmount")
        void cropFieldValues() throws Exception {
            mockMvc.perform(get("/api/yields").param("crop", "Rice"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].yieldAmount").value(150.0))
                    .andExpect(jsonPath("$[0].region").value("Uttar Pradesh"));
        }

        @Test
        @DisplayName("unknown crop returns empty array")
        void unknownCropReturnsEmpty() throws Exception {
            mockMvc.perform(get("/api/yields").param("crop", "Barley"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        @DisplayName("all records have required JSON fields (id, cropName, year, yieldAmount, region)")
        void responseFieldsPresent() throws Exception {
            mockMvc.perform(get("/api/yields"))
                    .andExpect(jsonPath("$[0].id").exists())
                    .andExpect(jsonPath("$[0].cropName").exists())
                    .andExpect(jsonPath("$[0].year").exists())
                    .andExpect(jsonPath("$[0].yieldAmount").exists())
                    .andExpect(jsonPath("$[0].region").exists());
        }
    }

    // ───────────────────────── /api/consumption ───────────────────────────────

    @Nested
    @DisplayName("GET /api/consumption")
    class Consumption {

        @Test
        @DisplayName("no params — returns all 3 seeded records")
        void allConsumption() throws Exception {
            mockMvc.perform(get("/api/consumption"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(3)));
        }

        @Test
        @DisplayName("?crop=Wheat — returns 2 wheat records")
        void filterByCrop() throws Exception {
            mockMvc.perform(get("/api/consumption").param("crop", "Wheat"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[*].cropName", everyItem(equalTo("Wheat"))));
        }

        @Test
        @DisplayName("?year=2022 — returns 2 records")
        void filterByYear() throws Exception {
            mockMvc.perform(get("/api/consumption").param("year", "2022"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[*].year", everyItem(equalTo(2022))));
        }

        @Test
        @DisplayName("?region=Punjab — returns 2 Punjab records ordered by year")
        void filterByRegion() throws Exception {
            mockMvc.perform(get("/api/consumption").param("region", "Punjab"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[0].year").value(2021))
                    .andExpect(jsonPath("$[1].year").value(2022));
        }

        @Test
        @DisplayName("consumptionAmount field is correctly serialised")
        void consumptionAmountFieldPresent() throws Exception {
            mockMvc.perform(get("/api/consumption").param("crop", "Rice"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].consumptionAmount").value(50.0));
        }
    }

    // ─────────────────────── /api/ethanol-targets ─────────────────────────────

    @Nested
    @DisplayName("GET /api/ethanol-targets")
    class EthanolTargets {

        @Test
        @DisplayName("no params — returns all 3 seeded targets")
        void allTargets() throws Exception {
            mockMvc.perform(get("/api/ethanol-targets"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(3)));
        }

        @Test
        @DisplayName("?fromYear=2021&toYear=2022 — returns 2 targets")
        void yearRange() throws Exception {
            mockMvc.perform(get("/api/ethanol-targets")
                            .param("fromYear", "2021")
                            .param("toYear", "2022"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)));
        }

        @Test
        @DisplayName("year range result is ordered ascending")
        void yearRangeOrdered() throws Exception {
            mockMvc.perform(get("/api/ethanol-targets")
                            .param("fromYear", "2021")
                            .param("toYear", "2023"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].year").value(2021))
                    .andExpect(jsonPath("$[1].year").value(2022))
                    .andExpect(jsonPath("$[2].year").value(2023));
        }

        @Test
        @DisplayName("blending percentage fields are present and correct")
        void blendingPercentageFields() throws Exception {
            mockMvc.perform(get("/api/ethanol-targets")
                            .param("fromYear", "2023")
                            .param("toYear", "2023"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].targetBlendingPercentage").value(20.0))
                    .andExpect(jsonPath("$[0].achievedBlendingPercentage").value(15.0));
        }

        @Test
        @DisplayName("out-of-range query returns empty array")
        void outOfRangeReturnsEmpty() throws Exception {
            mockMvc.perform(get("/api/ethanol-targets")
                            .param("fromYear", "2030")
                            .param("toYear", "2035"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        @DisplayName("only fromYear without toYear — falls back to getAllTargets()")
        void onlyFromYearFallsBack() throws Exception {
            mockMvc.perform(get("/api/ethanol-targets").param("fromYear", "2021"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(3)));
        }

        @Test
        @DisplayName("response contains required fields for all records")
        void responseFieldsPresent() throws Exception {
            mockMvc.perform(get("/api/ethanol-targets"))
                    .andExpect(jsonPath("$[0].id").exists())
                    .andExpect(jsonPath("$[0].year").exists())
                    .andExpect(jsonPath("$[0].targetBlendingPercentage").exists())
                    .andExpect(jsonPath("$[0].achievedBlendingPercentage").exists());
        }
    }

    // ─────────────────────────── CORS headers ─────────────────────────────────

    @Nested
    @DisplayName("CORS response headers")
    class CorsHeaders {

        @Test
        @DisplayName("OPTIONS preflight for /api/yields returns 200 with CORS headers")
        void preflightYields() throws Exception {
            mockMvc.perform(
                    org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .options("/api/yields")
                            .header("Origin", "http://localhost:5173")
                            .header("Access-Control-Request-Method", "GET")
            )
                    .andExpect(status().isOk())
                    .andExpect(header().exists("Access-Control-Allow-Origin"));
        }

        @Test
        @DisplayName("GET /api/health carries Access-Control-Allow-Origin for a browser origin")
        void getCorsHeader() throws Exception {
            mockMvc.perform(get("/api/health")
                            .header("Origin", "http://localhost:5173"))
                    .andExpect(status().isOk())
                    .andExpect(header().exists("Access-Control-Allow-Origin"));
        }
    }
}
