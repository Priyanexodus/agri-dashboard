package com.agri.dashboard.repository;

import com.agri.dashboard.model.EthanolTarget;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class EthanolTargetRepositoryTest {

    @Autowired
    private EthanolTargetRepository repository;

    @BeforeEach
    void seed() {
        repository.deleteAll();
        repository.save(EthanolTarget.builder()
                .year(2020).targetBlendingPercentage(8.5).achievedBlendingPercentage(7.0).build());
        repository.save(EthanolTarget.builder()
                .year(2021).targetBlendingPercentage(10.0).achievedBlendingPercentage(8.5).build());
        repository.save(EthanolTarget.builder()
                .year(2022).targetBlendingPercentage(12.0).achievedBlendingPercentage(10.0).build());
        repository.save(EthanolTarget.builder()
                .year(2023).targetBlendingPercentage(20.0).achievedBlendingPercentage(15.0).build());
    }

    @Nested
    @DisplayName("findByYear()")
    class FindByYear {

        @Test
        @DisplayName("returns Optional with target for known year")
        void findsExistingYear() {
            Optional<EthanolTarget> result = repository.findByYear(2022);
            assertThat(result).isPresent();
            assertThat(result.get().getTargetBlendingPercentage()).isEqualTo(12.0);
        }

        @Test
        @DisplayName("returns empty Optional for unknown year")
        void returnsEmptyForUnknownYear() {
            assertThat(repository.findByYear(2099)).isEmpty();
        }
    }

    @Nested
    @DisplayName("findByYearBetweenOrderByYearAsc()")
    class FindByYearRange {

        @Test
        @DisplayName("returns all targets in range 2021–2023 ordered ascending")
        void returnsRangeInOrder() {
            List<EthanolTarget> result = repository.findByYearBetweenOrderByYearAsc(2021, 2023);
            assertThat(result).hasSize(3)
                    .extracting(EthanolTarget::getYear)
                    .containsExactly(2021, 2022, 2023);
        }

        @Test
        @DisplayName("inclusive lower bound — 2020 is included when fromYear=2020")
        void inclusiveLowerBound() {
            List<EthanolTarget> result = repository.findByYearBetweenOrderByYearAsc(2020, 2020);
            assertThat(result).hasSize(1)
                    .first().extracting(EthanolTarget::getYear).isEqualTo(2020);
        }

        @Test
        @DisplayName("inclusive upper bound — 2023 is included when toYear=2023")
        void inclusiveUpperBound() {
            List<EthanolTarget> result = repository.findByYearBetweenOrderByYearAsc(2023, 2023);
            assertThat(result).hasSize(1);
        }

        @Test
        @DisplayName("returns empty list when range is completely out of scope")
        void emptyWhenOutOfRange() {
            assertThat(repository.findByYearBetweenOrderByYearAsc(2030, 2035)).isEmpty();
        }

        @Test
        @DisplayName("full range returns all four seeded records")
        void fullRangeReturnsAll() {
            List<EthanolTarget> all = repository.findByYearBetweenOrderByYearAsc(2020, 2023);
            assertThat(all).hasSize(4);
        }

        @Test
        @DisplayName("result is strictly ascending by year")
        void strictlyAscending() {
            List<EthanolTarget> result = repository.findByYearBetweenOrderByYearAsc(2020, 2023);
            assertThat(result).extracting(EthanolTarget::getYear)
                    .isSortedAccordingTo(Integer::compareTo);
        }
    }

    @Test
    @DisplayName("persisted entity has correct blending percentages")
    void entityIntegrity() {
        EthanolTarget saved = repository.findByYear(2023).orElseThrow();
        assertThat(saved.getTargetBlendingPercentage()).isEqualTo(20.0);
        assertThat(saved.getAchievedBlendingPercentage()).isEqualTo(15.0);
    }
}
