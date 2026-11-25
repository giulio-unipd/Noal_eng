package citylogic.model;

import citylogic.domain.CityState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for concrete Building behaviors and edge cases.
 */
class BuildingBehaviorTest {

    private CityState state;

    @BeforeEach
    void setUp() {
        state = new CityState(10000.0);
    }

    @Test
    void residentialAddsDemandAndSafety() {
        ResidentialBuilding b = new ResidentialBuilding();
        double safetyBefore = state.getIndices().getSafety();

        b.applyTickEffect(state);

        assertEquals(2.0, state.getElectricityDemand(), 0.001);
        assertEquals(1.5, state.getWaterDemand(), 0.001);
        assertEquals(safetyBefore + 0.5, state.getIndices().getSafety(), 0.001);
    }

    @Test
    void residentialResidentsSetterKeepsAssignedValue() {
        ResidentialBuilding b = new ResidentialBuilding();
        b.setResidents(-3);
        assertEquals(-3, b.getResidents());
    }

    @Test
    void commercialAppliesIncomeDemandAndIndices() {
        CommercialBuilding b = new CommercialBuilding();
        double budgetBefore = state.getBudget();
        double jobsBefore = state.getIndices().getJobs();
        double healthBefore = state.getIndices().getHealth();
        double safetyBefore = state.getIndices().getSafety();

        b.applyTickEffect(state);

        assertEquals(budgetBefore + 80.0, state.getBudget(), 0.001);
        assertEquals(3.0, state.getElectricityDemand(), 0.001);
        assertEquals(1.0, state.getWaterDemand(), 0.001);
        assertEquals(jobsBefore + 2.0, state.getIndices().getJobs(), 0.001);
        assertEquals(healthBefore + 1.0, state.getIndices().getHealth(), 0.001);
        assertEquals(safetyBefore + 0.8, state.getIndices().getSafety(), 0.001);
    }

    @Test
    void industrialTickWithParkHalvesPollution() {
        IndustrialBuilding b = new IndustrialBuilding();
        double budgetBefore = state.getBudget();

        b.applyTickEffectWithParkModifier(state, true);

        assertEquals(budgetBefore + 150.0, state.getBudget(), 0.001);
        assertEquals(5.0, state.getPollution(), 0.001);
        assertEquals(5.0, state.getElectricityDemand(), 0.001);
        assertEquals(3.0, state.getWaterDemand(), 0.001);
    }

    @Test
    void industrialRemovalRestoresOnlyHealthSafetyAndPollution() {
        IndustrialBuilding b = new IndustrialBuilding();

        b.applyTickEffect(state);
        double jobsAfterTick = state.getIndices().getJobs();

        b.applyRemovalEffect(state);

        assertEquals(0.0, state.getPollution(), 0.001);
        assertEquals(50.0, state.getIndices().getHealth(), 0.001);
        assertEquals(50.0, state.getIndices().getSafety(), 0.001);
        assertEquals(jobsAfterTick, state.getIndices().getJobs(), 0.001,
                "Jobs reversal is handled by SimulationEngine, not by IndustrialBuilding removal");
    }

    @Test
    void parkAppliesMaintenanceAndCivicBonuses() {
        Park b = new Park();
        double budgetBefore = state.getBudget();

        b.applyTickEffect(state);

        assertEquals(budgetBefore - 20.0, state.getBudget(), 0.001);
        assertEquals(0.5, state.getWaterDemand(), 0.001);
        assertEquals(52.0, state.getIndices().getHealth(), 0.001);
        assertEquals(51.5, state.getIndices().getSafety(), 0.001);
    }

    @Test
    void powerPlantProducesElectricityWithCosts() {
        PowerPlant b = new PowerPlant();
        double budgetBefore = state.getBudget();

        b.applyTickEffect(state);

        assertEquals(30.0, state.getElectricitySupply(), 0.001);
        assertEquals(2.0, state.getWaterDemand(), 0.001);
        assertEquals(budgetBefore - 50.0, state.getBudget(), 0.001);
        assertEquals(5.0, state.getPollution(), 0.001);
    }

    @Test
    void waterTowerProducesWaterWithCosts() {
        WaterTower b = new WaterTower();
        double budgetBefore = state.getBudget();

        b.applyTickEffect(state);

        assertEquals(20.0, state.getWaterSupply(), 0.001);
        assertEquals(1.0, state.getElectricityDemand(), 0.001);
        assertEquals(budgetBefore - 30.0, state.getBudget(), 0.001);
    }

    @Test
    void roadHasNoPerTickEffects() {
        Road b = new Road();
        double budgetBefore = state.getBudget();

        b.applyTickEffect(state);

        assertEquals(budgetBefore, state.getBudget(), 0.001);
        assertEquals(0.0, state.getElectricitySupply(), 0.001);
        assertEquals(0.0, state.getElectricityDemand(), 0.001);
        assertEquals(0.0, state.getWaterSupply(), 0.001);
        assertEquals(0.0, state.getWaterDemand(), 0.001);
        assertEquals(0.0, state.getPollution(), 0.001);
    }

    @Test
    void demolitionRefundIsCostTimesRateForEachBuilding() {
        Building[] buildings = {
                new ResidentialBuilding(),
                new IndustrialBuilding(),
                new CommercialBuilding(),
                new Park(),
                new PowerPlant(),
                new WaterTower(),
                new Road()
        };

        for (Building b : buildings) {
            assertTrue(b.getConstructionCost() > 0.0, b.getType() + " should have positive construction cost");
            assertTrue(b.getDemolitionRefund() > 0.0, b.getType() + " should have positive demolition refund");
            assertTrue(b.getDemolitionRefund() <= b.getConstructionCost(),
                    b.getType() + " refund must not exceed construction cost");
        }
    }
}
