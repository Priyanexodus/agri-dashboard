package com.agri.dashboard.repository;

import com.agri.dashboard.model.DomesticConsumption;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class DomesticConsumptionRepositoryTest {

    @Autowired
    private DomesticConsumptionRepository repository;

    @BeforeEach
    void seed() {
        repository.deleteAll();
        repository.save(DomesticConsumption.builder()
                .cropName("Wheat").year(2021).consumptionAmount(70.0).region("Punjab").build());
        repository.save(DomesticConsumption.builder()
                .cropName("Wheat").year(2022).consumptionAmount(75.0).region("Punjab").build());
        repository.save(DomesticConsumption.builder()
                .cropName("Wheat").year(2022).consumptionAmount(60.0).region("Haryana").build());
        repository.save(DomesticConsumption.builder()
                .cropName("Rice").year(2022).consumptionAmount(50.0).region("Punjab").build());
    }

    @Nested
    @DisplayName("findByCropNameIgnoreCase()")
    class FindByCropName {

        @Test
        @DisplayName("finds all Wheat records case-insensitively")
        void findsByName() {
            List<DomesticConsumption> result = repository.findByCropNameIgnoreCase("wheat");
            assertThat(result).hasSize(3);
        }

        @Test
        @DisplayName("returns empty for non-existent crop")
        void returnsEmpty() {
            assertThat(repository.findByCropNameIgnoreCase("Millet")).isEmpty();
        }
    }

    @Nested
    @DisplayName("findByYear()")
    class FindByYear {

        @Test
        @DisplayName("returns 3 records for 2022")
        void findsAllFor2022() {
            assertThat(repository.findByYear(2022)).hasSize(3);
        }

        @Test
        @DisplayName("returns 1 record for 2021")
        void findsOneFor2021() {
            List<DomesticConsumption> result = repository.findByYear(2021);
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getCropName()).isEqualTo("Wheat");
        }
    }

    @Nested
    @DisplayName("findByRegionIgnoreCaseOrderByYearAsc()")
    class FindByRegion {

        @Test
        @DisplayName("returns Punjab records ordered by year ascending")
        void orderedResult() {
            List<DomesticConsumption> result =
                    repository.findByRegionIgnoreCaseOrderByYearAsc("Punjab");
            assertThat(result).hasSize(3)
                    .extracting(DomesticConsumption::getYear)
                    .isSortedAccordingTo(Integer::compareTo);
        }

        @Test
        @DisplayName("is case-insensitive for region")
        void caseInsensitive() {
            assertThat(repository.findByRegionIgnoreCaseOrderByYearAsc("punjab")).hasSize(3);
        }

        @Test
        @DisplayName("Haryana has only 1 record")
        void haryanaHasOne() {
            assertThat(repository.findByRegionIgnoreCaseOrderByYearAsc("Haryana")).hasSize(1);
        }
    }

    @Test
    @DisplayName("count() reflects number of seeded records")
    void countMatchesSeedData() {
        assertThat(repository.count()).isEqualTo(4);
    }
}
