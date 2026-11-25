package citylogic.event;

import citylogic.domain.CityGrid;
import citylogic.domain.CityState;
import citylogic.model.CommercialBuilding;
import citylogic.model.PowerPlant;
import citylogic.model.ResidentialBuilding;
import citylogic.model.Road;
import citylogic.model.WaterTower;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for random events not covered by RandomEventTest:
 * BankLoanEvent, RobberyEvent, AttackEvent, WildfireEvent.
 */
class AdvancedRandomEventTest {

    private CityGrid grid;
    private CityState state;

    @BeforeEach
    void setUp() {
        grid = new CityGrid(6, 6);
        state = new CityState(10000.0);
    }

    @Test
    void bankLoanDoesNothingWhenBudgetIsNotNegative() {
        BankLoanEvent event = new BankLoanEvent();
        double before = state.getBudget();

        List<String> log = event.apply(state, grid);

        assertTrue(log.isEmpty());
        assertEquals(before, state.getBudget(), 0.001);
    }

    @Test
    void bankLoanCoversDeficitAndAddsEmergencyBuffer() {
        state.setBudget(-500.0);
        BankLoanEvent event = new BankLoanEvent();

        List<String> log = event.apply(state, grid);

        assertEquals(2000.0, state.getBudget(), 0.001,
                "Loan should cover deficit and add +2000 emergency budget");
        assertEquals(1, log.size());
        assertTrue(log.get(0).contains("BANK BAILOUT"));
    }

    @Test
    void robberyEffectiveProbabilityIsClampedBySafetyRange() {
        RobberyEvent event = new RobberyEvent(0.02);

        assertEquals(0.0, event.getEffectiveProbability(1000.0), 1e-9);
        assertEquals(0.02, event.getEffectiveProbability(-100.0), 1e-9);
        assertEquals(0.01, event.getEffectiveProbability(50.0), 1e-9);
    }

    @Test
    void robberyAppliesExpectedPenaltiesAndPopulationClamp() {
        state.setPopulation(0);
        RobberyEvent event = new RobberyEvent();
        double budgetBefore = state.getBudget();
        double jobsBefore = state.getIndices().getJobs();
        double healthBefore = state.getIndices().getHealth();
        double safetyBefore = state.getIndices().getSafety();

        List<String> log = event.apply(state, grid);

        assertEquals(budgetBefore - 300.0, state.getBudget(), 0.001);
        assertEquals(0, state.getPopulation(), "Population must not go below zero");
        assertEquals(jobsBefore - 1.0, state.getIndices().getJobs(), 0.001);
        assertEquals(healthBefore - 1.5, state.getIndices().getHealth(), 0.001);
        assertEquals(safetyBefore - 4.0, state.getIndices().getSafety(), 0.001);
        assertEquals(1, log.size());
        assertTrue(log.get(0).contains("Robbery"));
    }

    @Test
    void attackEffectiveProbabilityIsClampedBySafetyRange() {
        AttackEvent event = new AttackEvent(0.008);

        assertEquals(0.0, event.getEffectiveProbability(500.0), 1e-9);
        assertEquals(0.008, event.getEffectiveProbability(-10.0), 1e-9);
        assertEquals(0.004, event.getEffectiveProbability(50.0), 1e-9);
    }

    @Test
    void attackDestroysSingleAvailableTargetAndAppliesPenalties() {
        // Make destruction deterministic with exactly one eligible target.
        grid.getCell(0, 0).setOccupant(new CommercialBuilding());

        AttackEvent event = new AttackEvent();
        double budgetBefore = state.getBudget();
        double jobsBefore = state.getIndices().getJobs();
        double healthBefore = state.getIndices().getHealth();
        double safetyBefore = state.getIndices().getSafety();

        List<String> log = event.apply(state, grid);

        assertTrue(grid.getCell(0, 0).isEmpty(), "Only target should be destroyed");
        assertEquals(budgetBefore - 1000.0, state.getBudget(), 0.001);
        assertEquals(0, state.getPopulation(), "Population must not go below zero");
        assertEquals(jobsBefore - 2.0, state.getIndices().getJobs(), 0.001);
        assertEquals(healthBefore - 4.0, state.getIndices().getHealth(), 0.001);
        assertEquals(safetyBefore - 8.0, state.getIndices().getSafety(), 0.001);
        assertTrue(log.stream().anyMatch(m -> m.contains("destroyed")));
    }

    @Test
    void attackWithOnlyProtectedBuildingsDoesNotDestroyButStillAppliesPenalties() {
        grid.getCell(0, 0).setOccupant(new Road());
        grid.getCell(0, 1).setOccupant(new PowerPlant());
        grid.getCell(0, 2).setOccupant(new WaterTower());
        grid.getCell(0, 3).setOccupant(new ResidentialBuilding());

        AttackEvent event = new AttackEvent();
        double budgetBefore = state.getBudget();

        List<String> log = event.apply(state, grid);

        assertFalse(grid.getCell(0, 1).isEmpty(), "Last power plant must be protected");
        assertFalse(grid.getCell(0, 2).isEmpty(), "Last water tower must be protected");
        assertFalse(grid.getCell(0, 3).isEmpty(), "Last residential must be protected");
        assertEquals(budgetBefore - 1000.0, state.getBudget(), 0.001);
        assertTrue(log.stream().anyMatch(m -> m.contains("no buildings destroyed")));
    }

    @Test
    void wildfireDestroysUpToThreeBuildingsAndAppliesAggregateEffects() {
        // Exactly three candidates -> deterministic total destroyed.
        grid.getCell(0, 0).setOccupant(new CommercialBuilding());
        grid.getCell(0, 1).setOccupant(new CommercialBuilding());
        grid.getCell(0, 2).setOccupant(new CommercialBuilding());

        WildfireEvent event = new WildfireEvent(1.0);
        double budgetBefore = state.getBudget();
        double jobsBefore = state.getIndices().getJobs();
        double healthBefore = state.getIndices().getHealth();
        double safetyBefore = state.getIndices().getSafety();
        double pollutionBefore = state.getPollution();

        List<String> log = event.apply(state, grid);

        assertTrue(grid.getCell(0, 0).isEmpty());
        assertTrue(grid.getCell(0, 1).isEmpty());
        assertTrue(grid.getCell(0, 2).isEmpty());
        assertEquals(budgetBefore - 1200.0, state.getBudget(), 0.001);
        assertEquals(0, state.getPopulation(), "Population must remain clamped at zero");
        assertEquals(pollutionBefore + 8.0, state.getPollution(), 0.001);
        assertEquals(jobsBefore - 3.0, state.getIndices().getJobs(), 0.001);
        assertEquals(healthBefore - 6.0, state.getIndices().getHealth(), 0.001);
        assertEquals(safetyBefore - 5.0, state.getIndices().getSafety(), 0.001);
        assertTrue(log.stream().anyMatch(m -> m.contains("3 buildings destroyed")));
    }

    @Test
    void wildfireWithNoCandidatesLogsBlockedSpreadAndNoCost() {
        // All buildings protected or non-burnable.
        grid.getCell(1, 1).setOccupant(new Road());
        grid.getCell(1, 2).setOccupant(new PowerPlant());
        grid.getCell(1, 3).setOccupant(new WaterTower());
        grid.getCell(1, 4).setOccupant(new ResidentialBuilding());

        WildfireEvent event = new WildfireEvent(1.0);
        double budgetBefore = state.getBudget();

        List<String> log = event.apply(state, grid);

        assertEquals(budgetBefore, state.getBudget(), 0.001,
                "No destroyed buildings means no emergency cost");
        assertTrue(log.stream().anyMatch(m -> m.contains("fire spread blocked")));
        assertTrue(log.stream().anyMatch(m -> m.contains("0 buildings destroyed")));
    }
}
