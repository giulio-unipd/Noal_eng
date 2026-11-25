package citylogic.policy;

import citylogic.domain.CityState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for IndustrialExpansionPolicy and EnvironmentalTaxPolicy.
 * Verifies US-07: Strategy Pattern for city policies, including effects
 * on Satisfaction Indices and derived metrics (Happiness, PopGrowthRate).
 */
class CityPolicyTest {

    private CityState state;

    @BeforeEach
    void setUp() {
        state = new CityState(10000.0);
    }

    // --- Industrial Expansion Policy ---

    @Test
    void industrialExpansionBoostsJobs() {
        double jobsBefore = state.getIndices().getJobs();
        CityPolicy policy = new IndustrialExpansionPolicy();
        policy.applyPolicy(state);
        assertTrue(state.getIndices().getJobs() > jobsBefore,
                "Jobs should increase after Industrial Expansion");
    }

    @Test
    void industrialExpansionIncreasesBudget() {
        double budgetBefore = state.getBudget();
        CityPolicy policy = new IndustrialExpansionPolicy();
        policy.applyPolicy(state);
        assertTrue(state.getBudget() > budgetBefore,
                "Budget should increase after Industrial Expansion");
    }

    @Test
    void industrialExpansionIncreasesPollution() {
        state.setPollution(10.0);
        double pollutionBefore = state.getPollution();
        CityPolicy policy = new IndustrialExpansionPolicy();
        policy.applyPolicy(state);
        assertTrue(state.getPollution() > pollutionBefore,
                "Pollution should increase after Industrial Expansion");
    }

    @Test
    void industrialExpansionHasCorrectName() {
        CityPolicy policy = new IndustrialExpansionPolicy();
        assertEquals("Industrial Expansion", policy.getName());
    }

    // --- Environmental Tax Policy ---

    @Test
    void environmentalTaxBoostsHealthAndSafety() {
        double healthBefore = state.getIndices().getHealth();
        double safetyBefore = state.getIndices().getSafety();
        CityPolicy policy = new EnvironmentalTaxPolicy();
        policy.applyPolicy(state);
        assertTrue(state.getIndices().getHealth() > healthBefore,
                "Health should increase after Environmental Tax");
        assertTrue(state.getIndices().getSafety() > safetyBefore,
                "Safety should increase after Environmental Tax");
    }

    @Test
    void environmentalTaxReducesPollution() {
        state.updatePollution(10.0); // ensure there's pollution to reduce
        double pollutionBefore = state.getPollution();
        CityPolicy policy = new EnvironmentalTaxPolicy();
        policy.applyPolicy(state);
        assertTrue(state.getPollution() < pollutionBefore,
                "Pollution should decrease after Environmental Tax");
    }

    @Test
    void environmentalTaxPenalisesBudget() {
        double budgetBefore = state.getBudget();
        CityPolicy policy = new EnvironmentalTaxPolicy();
        policy.applyPolicy(state);
        assertTrue(state.getBudget() < budgetBefore,
                "Budget should decrease after Environmental Tax");
    }

    @Test
    void environmentalTaxHasCorrectName() {
        CityPolicy policy = new EnvironmentalTaxPolicy();
        assertEquals("Environmental Tax", policy.getName());
    }

    // --- Strategy Pattern: switching policies ---

    @Test
    void switchingPolicyChangesEffects() {
        CityPolicy industrial = new IndustrialExpansionPolicy();
        CityPolicy environmental = new EnvironmentalTaxPolicy();

        // Apply industrial: jobs go up
        double jobsBefore = state.getIndices().getJobs();
        industrial.applyPolicy(state);
        double jobsAfterIndustrial = state.getIndices().getJobs();
        assertTrue(jobsAfterIndustrial > jobsBefore);

        // Apply environmental: health goes up
        double healthBefore = state.getIndices().getHealth();
        environmental.applyPolicy(state);
        double healthAfterEnvironmental = state.getIndices().getHealth();
        assertTrue(healthAfterEnvironmental > healthBefore);
    }

    // --- US-07: Derived Metrics verification ---

    @Test
    void industrialExpansionAffectsPopulationGrowthRate() {
        // Jobs index drives population growth rate (Jobs / 5000)
        double rateBefore = state.getPopulationGrowthRate();
        CityPolicy policy = new IndustrialExpansionPolicy();
        policy.applyPolicy(state);
        double rateAfter = state.getPopulationGrowthRate();
        assertTrue(rateAfter > rateBefore,
                "Industrial Expansion boosts Jobs, which should increase PopGrowthRate");
    }

    @Test
    void environmentalTaxAffectsHappiness() {
        // Happiness = 0.6*Health + 0.4*Safety; environmental policy boosts both
        double happinessBefore = state.getHappiness();
        CityPolicy policy = new EnvironmentalTaxPolicy();
        policy.applyPolicy(state);
        double happinessAfter = state.getHappiness();
        assertTrue(happinessAfter > happinessBefore,
                "Environmental Tax boosts Health and Safety, which should increase Happiness");
    }

    @Test
    void policiesImplementCommonInterface() {
        // Verify both policies are assignable to CityPolicy (Open/Closed Principle)
        CityPolicy industrial = new IndustrialExpansionPolicy();
        CityPolicy environmental = new EnvironmentalTaxPolicy();
        assertInstanceOf(CityPolicy.class, industrial);
        assertInstanceOf(CityPolicy.class, environmental);
    }

    @Test
    void customPolicyWithoutModifyingExistingClasses() {
        // Verify Open/Closed: a new policy can be created as a standalone Strategy
        CityPolicy custom = new CityPolicy() {
            @Override
            public void applyPolicy(CityState s) {
                s.updateIndices(5.0, 5.0, 5.0);
            }
            @Override
            public String getName() { return "Custom Test Policy"; }
        };

        double jobsBefore = state.getIndices().getJobs();
        custom.applyPolicy(state);
        assertEquals(jobsBefore + 5.0, state.getIndices().getJobs(), 0.001,
                "Custom policy should work through the CityPolicy interface");
        assertEquals("Custom Test Policy", custom.getName());
    }
}
