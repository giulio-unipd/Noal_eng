package citylogic.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for SatisfactionIndices: updates, clamping, derived metrics.
 */
class SatisfactionIndicesTest {

    private SatisfactionIndices indices;

    @BeforeEach
    void setUp() {
        indices = new SatisfactionIndices();
    }

    @Test
    void defaultValuesAre50() {
        assertEquals(50.0, indices.getJobs());
        assertEquals(50.0, indices.getHealth());
        assertEquals(50.0, indices.getSafety());
    }

    @Test
    void updateAppliesDeltas() {
        indices.update(5, -3, 10);
        assertEquals(55.0, indices.getJobs());
        assertEquals(47.0, indices.getHealth());
        assertEquals(60.0, indices.getSafety());
    }

    @Test
    void updateClampsToBounds() {
        indices.update(60, -60, 0);
        assertEquals(100.0, indices.getJobs());
        assertEquals(0.0, indices.getHealth());
    }

    @Test
    void happinessIsWeightedAverageOfHealthAndSafety() {
        // Health=50, Safety=50 → 0.6*50 + 0.4*50 = 50
        assertEquals(50.0, indices.getHappiness(), 0.001);

        indices.update(0, 10, -10);
        // Health=60, Safety=40 → 0.6*60 + 0.4*40 = 52
        assertEquals(52.0, indices.getHappiness(), 0.001);
    }

    @Test
    void populationGrowthRateDerivedFromJobs() {
        // Jobs=50 → 50/5000 = 0.01
        assertEquals(0.01, indices.getPopulationGrowthRate(), 0.0001);
    }

    @Test
    void resetRestoresDefaults() {
        indices.update(20, -30, 10);
        indices.reset();
        assertEquals(50.0, indices.getJobs());
        assertEquals(50.0, indices.getHealth());
        assertEquals(50.0, indices.getSafety());
    }

    @Test
    void scaleWeightsMultipliesValues() {
        indices.scaleWeights(1.2, 0.8, 1.0);
        assertEquals(60.0, indices.getJobs(), 0.001);
        assertEquals(40.0, indices.getHealth(), 0.001);
        assertEquals(50.0, indices.getSafety(), 0.001);
    }
}
