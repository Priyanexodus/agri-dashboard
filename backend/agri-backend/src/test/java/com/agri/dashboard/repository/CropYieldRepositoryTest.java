package com.agri.dashboard.repository;

import com.agri.dashboard.model.CropYield;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Repository slice test for {@link CropYieldRepository}.
 *
 * {@code @DataJpaTest} spins up only the JPA/Hibernate layer + H2.
 * No web or service context is loaded — very fast.
 */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class CropYieldRepositoryTest {

    @Autowired
    private CropYieldRepository repository;

    @BeforeEach
    void seed() {
        repository.deleteAll();
        repository.save(CropYield.builder()
                .cropName("Sugarcane").year(2021).yieldAmount(290.0).region("Maharashtra").build());
        repository.save(CropYield.builder()
                .cropName("Sugarcane").year(2022).yieldAmount(310.0).region("Maharashtra").build());
        repository.save(CropYield.builder()
                .cropName("Sugarcane").year(2022).yieldAmount(280.0).region("Uttar Pradesh").build());
        repository.save(CropYield.builder()
                .cropName("Rice").year(2022).yieldAmount(150.0).region("Maharashtra").build());
    }

    @Nested
    @DisplayName("findByCropNameIgnoreCase()")
    class FindByCropName {

        @Test
        @DisplayName("finds all sugarcane records regardless of case")
        void findsMatchingRecords() {
            List<CropYield> result = repository.findByCropNameIgnoreCase("sugarcane");
            assertThat(result).hasSize(3)
                    .extracting(CropYield::getCropName)
                    .containsOnly("Sugarcane");
        }

        @Test
        @DisplayName("is case-insensitive — uppercase input works")
        void caseInsensitiveUpperCase() {
            assertThat(repository.findByCropNameIgnoreCase("SUGARCANE")).hasSize(3);
        }

        @Test
        @DisplayName("returns empty when crop name does not exist")
        void returnsEmptyForUnknown() {
            assertThat(repository.findByCropNameIgnoreCase("Barley")).isEmpty();
        }
    }

    @Nested
    @DisplayName("findByYear()")
    class FindByYear {

        @Test
        @DisplayName("returns all records for 2022")
        void findsAllFor2022() {
            List<CropYield> result = repository.findByYear(2022);
            assertThat(result).hasSize(3)
                    .extracting(CropYield::getYear)
                    .containsOnly(2022);
        }

        @Test
        @DisplayName("returns only one record for 2021")
        void findsOneFor2021() {
            List<CropYield> result = repository.findByYear(2021);
            assertThat(result).hasSize(1)
                    .first().extracting(CropYield::getCropName).isEqualTo("Sugarcane");
        }

        @Test
        @DisplayName("returns empty for a year with no data")
        void returnsEmptyForMissingYear() {
            assertThat(repository.findByYear(1999)).isEmpty();
        }
    }

    @Nested
    @DisplayName("findByRegionIgnoreCaseOrderByYearAsc()")
    class FindByRegion {

        @Test
        @DisplayName("returns Maharashtra records ordered ascending by year")
        void orderedByYearAsc() {
            List<CropYield> result = repository.findByRegionIgnoreCaseOrderByYearAsc("Maharashtra");

            assertThat(result).hasSize(3)
                    .extracting(CropYield::getYear)
                    .isSortedAccordingTo(Integer::compareTo);
        }

        @Test
        @DisplayName("region filter is case-insensitive")
        void caseInsensitiveRegion() {
            assertThat(repository.findByRegionIgnoreCaseOrderByYearAsc("maharashtra")).hasSize(3);
            assertThat(repository.findByRegionIgnoreCaseOrderByYearAsc("MAHARASHTRA")).hasSize(3);
        }

        @Test
        @DisplayName("returns empty for unknown region")
        void emptyForUnknownRegion() {
            assertThat(repository.findByRegionIgnoreCaseOrderByYearAsc("Goa")).isEmpty();
        }
    }

    @Nested
    @DisplayName("findByCropNameAndYear() — custom JPQL query")
    class FindByCropNameAndYear {

        @Test
        @DisplayName("returns exact crop+year match")
        void exactMatch() {
            List<CropYield> result = repository.findByCropNameAndYear("Sugarcane", 2022);
            assertThat(result).hasSize(2)   // MH + UP both in 2022
                    .extracting(CropYield::getRegion)
                    .containsExactlyInAnyOrder("Maharashtra", "Uttar Pradesh");
        }

        @Test
        @DisplayName("JPQL query is also case-insensitive")
        void caseInsensitiveJpql() {
            assertThat(repository.findByCropNameAndYear("SUGARCANE", 2022)).hasSize(2);
        }

        @Test
        @DisplayName("returns empty when year does not match")
        void emptyWhenYearMismatch() {
            assertThat(repository.findByCropNameAndYear("Rice", 2021)).isEmpty();
        }
    }

    @Test
    @DisplayName("save() persists entity and generates a non-null ID")
    void saveGeneratesId() {
        CropYield saved = repository.save(
                CropYield.builder().cropName("Corn").year(2024).yieldAmount(50.0).region("Rajasthan").build()
        );
        assertThat(saved.getId()).isNotNull().isPositive();
    }

    @Test
    @DisplayName("deleteAll() removes all persisted records")
    void deleteAllClearsTable() {
        repository.deleteAll();
        assertThat(repository.findAll()).isEmpty();
    }
}
