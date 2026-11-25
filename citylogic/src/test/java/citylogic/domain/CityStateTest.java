package citylogic.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for CityState: metrics, indices, derived values, observers.
 */
class CityStateTest {

    private CityState state;

    @BeforeEach
    void setUp() {
        state = new CityState(10000.0);
    }

    @Test
    void initialStateHasCorrectDefaults() {
        assertEquals(10000.0, state.getBudget());
        assertEquals(0, state.getPopulation());
        assertEquals(0.0, state.getPollution());
        assertEquals(0, state.getCurrentTick());
    }

    @Test
    void initialSatisfactionIndicesAreDefault() {
        SatisfactionIndices indices = state.getIndices();
        assertEquals(50.0, indices.getJobs());
        assertEquals(50.0, indices.getHealth());
        assertEquals(50.0, indices.getSafety());
    }

    @Test
    void updateBudgetAddsDelta() {
        state.updateBudget(-500);
        assertEquals(9500.0, state.getBudget());
        state.updateBudget(200);
        assertEquals(9700.0, state.getBudget());
    }

    @Test
    void updatePopulationClampsToZero() {
        state.updatePopulation(100);
        assertEquals(100, state.getPopulation());
        state.updatePopulation(-200);
        assertEquals(0, state.getPopulation());
    }

    @Test
    void updatePollutionClampsToZero() {
        state.updatePollution(5.0);
        assertEquals(5.0, state.getPollution());
        state.updatePollution(-10.0);
        assertEquals(0.0, state.getPollution());
    }

    @Test
    void happinessIsDerivedFromHealthAndSafety() {
        // Default indices: Health=50, Safety=50
        // Happiness = 0.6*50 + 0.4*50 = 50
        assertEquals(50.0, state.getHappiness(), 0.001);
    }

    @Test
    void populationGrowthRateIsDerivedFromJobs() {
        // Default Jobs=50 → growth rate = 50/5000 = 0.01
        assertEquals(0.01, state.getPopulationGrowthRate(), 0.0001);
    }

    @Test
    void electricityBalanceIsSupplyMinusDemand() {
        state.addElectricitySupply(30);
        state.addElectricityDemand(10);
        assertEquals(20.0, state.getElectricityBalance());
    }

    @Test
    void waterBalanceIsSupplyMinusDemand() {
        state.addWaterSupply(20);
        state.addWaterDemand(5);
        assertEquals(15.0, state.getWaterBalance());
    }

    @Test
    void resetTickAccumulatorsClearsResourceValues() {
        state.addElectricitySupply(50);
        state.addElectricityDemand(30);
        state.addWaterSupply(20);
        state.addWaterDemand(10);

        state.resetTickAccumulators();

        assertEquals(0.0, state.getElectricityBalance());
        assertEquals(0.0, state.getWaterBalance());
    }

    @Test
    void incrementTickAdvancesCounter() {
        assertEquals(0, state.getCurrentTick());
        state.incrementTick();
        assertEquals(1, state.getCurrentTick());
    }

    @Test
    void observerIsNotifiedOnNotify() {
        boolean[] notified = {false};
        state.registerObserver(s -> notified[0] = true);
        state.notifyObservers();
        assertTrue(notified[0]);
    }

    @Test
    void observerCanBeRemoved() {
        boolean[] notified = {false};
        citylogic.observer.CityStateObserver observer = s -> notified[0] = true;
        state.registerObserver(observer);
        state.removeObserver(observer);
        state.notifyObservers();
        assertFalse(notified[0]);
    }
}
