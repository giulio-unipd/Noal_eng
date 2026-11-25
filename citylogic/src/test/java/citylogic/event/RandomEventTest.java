package citylogic.event;

import citylogic.domain.CityGrid;
import citylogic.domain.CityState;
import citylogic.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for RandomEvent implementations (US-14):
 * FireEvent, EconomicCrashEvent, HeatwaveEvent.
 */
class RandomEventTest {

    private CityGrid grid;
    private CityState state;

    @BeforeEach
    void setUp() {
        grid = new CityGrid(5, 5);
        state = new CityState(10000.0);
    }

    // ---- FireEvent tests ----

    @Test
    void fireEventNameAndProbability() {
        FireEvent fire = new FireEvent();
        assertEquals("Fire", fire.getName());
        assertEquals(0.05, fire.getProbability(), 0.001);
    }

    @Test
    void fireEventCustomProbability() {
        FireEvent fire = new FireEvent(0.10);
        assertEquals(0.10, fire.getProbability(), 0.001);
    }

    @Test
    void fireEventDestroysBuildingAndReducesBudget() {
        // Place a commercial building (not a growth-critical last-of-kind building)
        grid.getCell(0, 0).setOccupant(new CommercialBuilding());
        double budgetBefore = state.getBudget();

        FireEvent fire = new FireEvent();
        List<String> log = fire.apply(state, grid);

        // Building should be removed
        assertTrue(grid.getCell(0, 0).isEmpty());
        // Budget should decrease by 500
        assertEquals(budgetBefore - 500.0, state.getBudget(), 0.01);
        // Log should contain fire message
        assertFalse(log.isEmpty());
        assertTrue(log.get(0).contains("Fire"));
    }

    @Test
    void fireEventDoesNotDestroyRoads() {
        // Place only roads
        grid.getCell(0, 0).setOccupant(new Road());
        grid.getCell(0, 1).setOccupant(new Road());

        FireEvent fire = new FireEvent();
        List<String> log = fire.apply(state, grid);

        // Roads should not be destroyed
        assertFalse(grid.getCell(0, 0).isEmpty());
        assertFalse(grid.getCell(0, 1).isEmpty());
        assertTrue(log.get(0).contains("no buildings to burn"));
    }

    @Test
    void fireEventDoesNotDestroyLastPowerPlant() {
        // Only one power plant — it is vital and must be protected
        grid.getCell(0, 0).setOccupant(new PowerPlant());

        FireEvent fire = new FireEvent();
        List<String> log = fire.apply(state, grid);

        assertFalse(grid.getCell(0, 0).isEmpty());
        assertTrue(log.get(0).contains("no buildings to burn"));
    }

    @Test
    void fireEventCanDestroyDuplicatePowerPlant() {
        // Two power plants — one can burn
        grid.getCell(0, 0).setOccupant(new PowerPlant());
        grid.getCell(0, 1).setOccupant(new PowerPlant());

        FireEvent fire = new FireEvent();
        fire.apply(state, grid);

        // At least one should still be present after the fire
        boolean anyRemaining = !grid.getCell(0, 0).isEmpty() || !grid.getCell(0, 1).isEmpty();
        assertTrue(anyRemaining);
    }

    @Test
    void fireEventDoesNotDestroyLastWaterTower() {
        // Only one water tower — it is vital and must be protected
        grid.getCell(0, 0).setOccupant(new WaterTower());

        FireEvent fire = new FireEvent();
        List<String> log = fire.apply(state, grid);

        assertFalse(grid.getCell(0, 0).isEmpty());
        assertTrue(log.get(0).contains("no buildings to burn"));
    }

    @Test
    void fireEventDoesNotDestroyLastResidential() {
        // Only one residential — destroying it would freeze population growth forever
        grid.getCell(0, 0).setOccupant(new ResidentialBuilding());

        FireEvent fire = new FireEvent();
        List<String> log = fire.apply(state, grid);

        assertFalse(grid.getCell(0, 0).isEmpty());
        assertTrue(log.get(0).contains("no buildings to burn"));
    }

    @Test
    void fireEventCanDestroyDuplicateResidential() {
        // Two residentials — one can burn
        grid.getCell(0, 0).setOccupant(new ResidentialBuilding());
        grid.getCell(0, 1).setOccupant(new ResidentialBuilding());

        FireEvent fire = new FireEvent();
        fire.apply(state, grid);

        boolean anyRemaining = !grid.getCell(0, 0).isEmpty() || !grid.getCell(0, 1).isEmpty();
        assertTrue(anyRemaining);
    }

    @Test
    void fireEventOnEmptyGridLogsMessage() {
        FireEvent fire = new FireEvent();
        List<String> log = fire.apply(state, grid);

        assertEquals(1, log.size());
        assertTrue(log.get(0).contains("no buildings to burn"));
    }

    // ---- EconomicCrashEvent tests ----

    @Test
    void economicCrashNameAndProbability() {
        EconomicCrashEvent crash = new EconomicCrashEvent();
        assertEquals("Economic Crash", crash.getName());
        assertEquals(0.03, crash.getProbability(), 0.001);
    }

    @Test
    void economicCrashReducesBudgetBy20Percent() {
        double budgetBefore = state.getBudget();
        EconomicCrashEvent crash = new EconomicCrashEvent();
        List<String> log = crash.apply(state, grid);

        double expectedLoss = budgetBefore * 0.20;
        assertEquals(budgetBefore - expectedLoss, state.getBudget(), 0.01);
        assertTrue(log.get(0).contains("Economic Crash"));
    }

    @Test
    void economicCrashReducesJobsIndex() {
        double jobsBefore = state.getIndices().getJobs();
        EconomicCrashEvent crash = new EconomicCrashEvent();
        crash.apply(state, grid);

        assertEquals(jobsBefore - 8.0, state.getIndices().getJobs(), 0.01);
    }

    @Test
    void economicCrashCustomProbability() {
        EconomicCrashEvent crash = new EconomicCrashEvent(0.50);
        assertEquals(0.50, crash.getProbability(), 0.001);
    }

    // ---- HeatwaveEvent tests ----

    @Test
    void heatwaveNameAndProbability() {
        HeatwaveEvent heatwave = new HeatwaveEvent();
        assertEquals("Heatwave", heatwave.getName());
        assertEquals(0.04, heatwave.getProbability(), 0.001);
    }

    @Test
    void heatwaveDoublesElectricityDemand() {
        // Simulate some electricity demand
        state.addElectricityDemand(50.0);
        double demandBefore = state.getElectricityDemand();

        HeatwaveEvent heatwave = new HeatwaveEvent();
        heatwave.apply(state, grid);

        assertEquals(demandBefore * 2, state.getElectricityDemand(), 0.01);
    }

    @Test
    void heatwaveReducesHealthIndex() {
        double healthBefore = state.getIndices().getHealth();
        HeatwaveEvent heatwave = new HeatwaveEvent();
        heatwave.apply(state, grid);

        assertEquals(healthBefore - 5.0, state.getIndices().getHealth(), 0.01);
    }

    @Test
    void heatwaveCustomProbability() {
        HeatwaveEvent heatwave = new HeatwaveEvent(0.80);
        assertEquals(0.80, heatwave.getProbability(), 0.001);
    }

    @Test
    void heatwaveLogContainsDetails() {
        state.addElectricityDemand(30.0);
        HeatwaveEvent heatwave = new HeatwaveEvent();
        List<String> log = heatwave.apply(state, grid);

        assertFalse(log.isEmpty());
        assertTrue(log.get(0).contains("Heatwave"));
        assertTrue(log.get(0).contains("electricity demand doubled"));
    }

    // ---- RobberyEvent tests ----

    @Test
    void robberyNameAndBaseProbability() {
        RobberyEvent robbery = new RobberyEvent();
        assertEquals("Robbery", robbery.getName());
        assertEquals(0.02, robbery.getProbability(), 0.001);
    }

    @Test
    void robberyReducesBudgetAndIndices() {
        double budgetBefore = state.getBudget();
        double safetyBefore = state.getIndices().getSafety();
        double healthBefore = state.getIndices().getHealth();

        RobberyEvent robbery = new RobberyEvent();
        robbery.apply(state, grid);

        assertEquals(budgetBefore - 300.0, state.getBudget(), 0.01);
        assertEquals(safetyBefore - 4.0, state.getIndices().getSafety(), 0.01);
        assertEquals(healthBefore - 1.5, state.getIndices().getHealth(), 0.01);
    }

    @Test
    void robberyEffectiveProbabilityScalesWithInsecurity() {
        RobberyEvent robbery = new RobberyEvent(0.10);
        // At safety 100, effective probability is 0
        assertEquals(0.0, robbery.getEffectiveProbability(100.0), 0.001);
        // At safety 0, effective probability equals base
        assertEquals(0.10, robbery.getEffectiveProbability(0.0), 0.001);
        // At safety 50, effective probability is half the base
        assertEquals(0.05, robbery.getEffectiveProbability(50.0), 0.001);
    }

    @Test
    void robberyLogContainsDetails() {
        RobberyEvent robbery = new RobberyEvent();
        List<String> log = robbery.apply(state, grid);

        assertFalse(log.isEmpty());
        assertTrue(log.get(0).contains("Robbery"));
        assertTrue(log.get(0).contains("Safety"));
    }

    // ---- AttackEvent tests ----

    @Test
    void attackNameAndBaseProbability() {
        AttackEvent attack = new AttackEvent();
        assertEquals("Terrorist Attack", attack.getName());
        assertEquals(0.008, attack.getProbability(), 0.001);
    }

    @Test
    void attackDestroysBuildingAndAffectsMetrics() {
        grid.getCell(0, 0).setOccupant(new CommercialBuilding());
        double budgetBefore = state.getBudget();
        double safetyBefore = state.getIndices().getSafety();

        AttackEvent attack = new AttackEvent();
        attack.apply(state, grid);

        assertTrue(grid.getCell(0, 0).isEmpty());
        assertEquals(budgetBefore - 1000.0, state.getBudget(), 0.01);
        assertEquals(safetyBefore - 8.0, state.getIndices().getSafety(), 0.01);
    }

    @Test
    void attackProtectsLastOfKindBuildings() {
        // Only one residential — must be protected
        grid.getCell(0, 0).setOccupant(new ResidentialBuilding());

        AttackEvent attack = new AttackEvent();
        attack.apply(state, grid);

        assertFalse(grid.getCell(0, 0).isEmpty());
    }

    @Test
    void attackEffectiveProbabilityScalesWithInsecurity() {
        AttackEvent attack = new AttackEvent(0.10);
        assertEquals(0.0, attack.getEffectiveProbability(100.0), 0.001);
        assertEquals(0.10, attack.getEffectiveProbability(0.0), 0.001);
    }

    // ---- WildfireEvent tests ----

    @Test
    void wildfireNameAndProbability() {
        WildfireEvent wildfire = new WildfireEvent();
        assertEquals("Wildfire", wildfire.getName());
        assertEquals(0.25, wildfire.getProbability(), 0.001);
    }

    @Test
    void wildfireDestroysMultipleBuildings() {
        // Place several burnable buildings
        grid.getCell(0, 0).setOccupant(new CommercialBuilding());
        grid.getCell(0, 1).setOccupant(new CommercialBuilding());
        grid.getCell(0, 2).setOccupant(new IndustrialBuilding());
        grid.getCell(0, 3).setOccupant(new IndustrialBuilding());

        int before = (int) grid.getOccupiedCells().stream().count();
        WildfireEvent wildfire = new WildfireEvent();
        wildfire.apply(state, grid);
        int after = (int) grid.getOccupiedCells().stream().count();

        assertTrue(after < before, "Wildfire should destroy at least one building");
        assertTrue(before - after <= 3, "Wildfire should destroy at most 3 buildings");
    }

    @Test
    void wildfireAffectsBudgetPollutionAndIndices() {
        grid.getCell(0, 0).setOccupant(new CommercialBuilding());
        double budgetBefore = state.getBudget();
        double pollutionBefore = state.getPollution();
        double safetyBefore = state.getIndices().getSafety();

        WildfireEvent wildfire = new WildfireEvent();
        wildfire.apply(state, grid);

        assertTrue(state.getBudget() < budgetBefore);
        assertEquals(pollutionBefore + 8.0, state.getPollution(), 0.01);
        assertEquals(safetyBefore - 5.0, state.getIndices().getSafety(), 0.01);
    }

    @Test
    void wildfireProtectsLastOfKindBuildings() {
        // Only one residential, one power plant — both protected
        grid.getCell(0, 0).setOccupant(new ResidentialBuilding());
        grid.getCell(0, 1).setOccupant(new PowerPlant());

        WildfireEvent wildfire = new WildfireEvent();
        List<String> log = wildfire.apply(state, grid);

        assertFalse(grid.getCell(0, 0).isEmpty());
        assertFalse(grid.getCell(0, 1).isEmpty());
        assertTrue(log.stream().anyMatch(l -> l.contains("fire spread blocked")));
    }
}
