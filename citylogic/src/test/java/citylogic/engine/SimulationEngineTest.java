package citylogic.engine;

import citylogic.domain.CityState;
import citylogic.event.EconomicCrashEvent;
import citylogic.event.FireEvent;
import citylogic.event.HeatwaveEvent;
import citylogic.event.RandomEvent;
import citylogic.model.BuildingType;
import citylogic.observer.StatusLogger;
import citylogic.policy.CityPolicy;
import citylogic.policy.EnvironmentalTaxPolicy;
import citylogic.policy.IndustrialExpansionPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for SimulationEngine:
 * US-01 (init), US-02 (placement), US-12 (demolition),
 * US-03/US-13/US-15 (causal chain, resources, satisfaction indices).
 */
class SimulationEngineTest {

    private SimulationEngine engine;

    @BeforeEach
    void setUp() {
        engine = new SimulationEngine(20, 20, 10000.0);
        // Disable random events in unit tests to keep outcomes deterministic
        engine.setRandomEventsEnabled(false);
    }

    // ---- US-01: Initialize a New City Simulation ----

    @Test
    void newCityHasEmptyGrid() {
        assertTrue(engine.getCityGrid().getOccupiedCells().isEmpty());
    }

    @Test
    void newCityHasDefaultBudget() {
        assertEquals(10000.0, engine.getCityState().getBudget());
    }

    @Test
    void newCityHasZeroPopulation() {
        assertEquals(0, engine.getCityState().getPopulation());
    }

    @Test
    void newCityHasZeroPollution() {
        assertEquals(0.0, engine.getCityState().getPollution());
    }

    @Test
    void newCityHasTickZero() {
        assertEquals(0, engine.getCityState().getCurrentTick());
    }

    @Test
    void newCityHasDefaultSatisfactionIndices() {
        var indices = engine.getCityState().getIndices();
        assertEquals(50.0, indices.getJobs());
        assertEquals(50.0, indices.getHealth());
        assertEquals(50.0, indices.getSafety());
    }

    @Test
    void happinessIsDerivedNotStored() {
        assertEquals(50.0, engine.getCityState().getHappiness(), 0.001);
    }

    // ---- US-02: Place Buildings on the Grid ----

    @Test
    void placeRoadOnEmptyCell() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        assertFalse(engine.getCityGrid().getCell(5, 5).isEmpty());
        assertEquals(BuildingType.ROAD, engine.getCityGrid().getCell(5, 5).getOccupant().getType());
    }

    @Test
    void placeRoadDeductsCost() {
        double budgetBefore = engine.getCityState().getBudget();
        engine.placeBuilding(BuildingType.ROAD, 0, 0);
        assertTrue(engine.getCityState().getBudget() < budgetBefore);
    }

    @Test
    void placeBuildingAdjacentToRoad() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 5, 6);
        assertFalse(engine.getCityGrid().getCell(5, 6).isEmpty());
    }

    @Test
    void placeBuildingNotAdjacentToRoadThrows() {
        assertThrows(PlacementException.class, () ->
                engine.placeBuilding(BuildingType.RESIDENTIAL, 10, 10));
    }

    @Test
    void placeOnOccupiedCellThrows() {
        engine.placeBuilding(BuildingType.ROAD, 3, 3);
        assertThrows(PlacementException.class, () ->
                engine.placeBuilding(BuildingType.ROAD, 3, 3));
    }

    @Test
    void insufficientBudgetThrows() {
        SimulationEngine poorEngine = new SimulationEngine(20, 20, 10.0);
        assertThrows(PlacementException.class, () ->
                poorEngine.placeBuilding(BuildingType.ROAD, 0, 0));
    }

    @Test
    void placeAllBuildingTypes() {
        // Place roads first for connectivity
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.ROAD, 5, 4);
        engine.placeBuilding(BuildingType.ROAD, 5, 6);
        engine.placeBuilding(BuildingType.ROAD, 5, 7);
        engine.placeBuilding(BuildingType.ROAD, 5, 8);
        engine.placeBuilding(BuildingType.ROAD, 5, 9);

        engine.placeBuilding(BuildingType.RESIDENTIAL, 4, 5);
        engine.placeBuilding(BuildingType.INDUSTRIAL, 4, 4);
        engine.placeBuilding(BuildingType.COMMERCIAL, 4, 6);
        engine.placeBuilding(BuildingType.POWER_PLANT, 4, 7);
        engine.placeBuilding(BuildingType.WATER_TOWER, 4, 8);
        engine.placeBuilding(BuildingType.PARK, 4, 9);

        assertEquals(12, engine.getCityGrid().getOccupiedCells().size());
    }

    @Test
    void industrialNearResidentialAppliesHealthPenalty() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 5, 6);
        double healthBefore = engine.getCityState().getIndices().getHealth();

        engine.placeBuilding(BuildingType.ROAD, 5, 7);
        engine.placeBuilding(BuildingType.INDUSTRIAL, 5, 8);
        // Industrial is within 2 cells of residential (distance = 2)
        double healthAfter = engine.getCityState().getIndices().getHealth();
        assertTrue(healthAfter < healthBefore,
                "Health should decrease when industrial is placed near residential");
    }

    // ---- US-12: Demolish Buildings ----

    @Test
    void demolishReturnsCellToEmpty() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.demolishBuilding(5, 5);
        assertTrue(engine.getCityGrid().getCell(5, 5).isEmpty());
    }

    @Test
    void demolishRefundsBudget() {
        double budgetBefore = engine.getCityState().getBudget();
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        double budgetAfterPlace = engine.getCityState().getBudget();
        engine.demolishBuilding(5, 5);
        double budgetAfterDemolish = engine.getCityState().getBudget();

        assertTrue(budgetAfterDemolish > budgetAfterPlace,
                "Budget should increase after demolition refund");
        assertTrue(budgetAfterDemolish < budgetBefore,
                "Refund should be partial, not full");
    }

    @Test
    void demolishEmptyCellThrows() {
        assertThrows(PlacementException.class, () ->
                engine.demolishBuilding(10, 10));
    }

    @Test
    void demolishAllowsNewConstruction() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.demolishBuilding(5, 5);
        // Should be able to place a new building on the same cell
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        assertFalse(engine.getCityGrid().getCell(5, 5).isEmpty());
    }

    @Test
    void observerNotifiedOnPlacement() {
        boolean[] notified = {false};
        engine.getCityState().registerObserver(s -> notified[0] = true);
        engine.placeBuilding(BuildingType.ROAD, 0, 0);
        assertTrue(notified[0]);
    }

    @Test
    void observerNotifiedOnDemolition() {
        engine.placeBuilding(BuildingType.ROAD, 0, 0);
        boolean[] notified = {false};
        engine.getCityState().registerObserver(s -> notified[0] = true);
        engine.demolishBuilding(0, 0);
        assertTrue(notified[0]);
    }

    // ---- Basic nextTick ----

    @Test
    void nextTickIncrementsTick() {
        engine.nextTick();
        assertEquals(1, engine.getCityState().getCurrentTick());
    }

    @Test
    void nextTickAppliesBuildingEffects() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.INDUSTRIAL, 5, 6);
        double budgetBefore = engine.getCityState().getBudget();
        engine.nextTick();
        // Industrial adds income per tick
        assertTrue(engine.getCityState().getBudget() > budgetBefore);
        assertTrue(engine.getCityState().getPollution() > 0);
    }

    // ---- US-03: City State as Central Domain Object ----

    @Test
    void cityStateHoldsDirectMetrics() {
        CityState state = engine.getCityState();
        assertNotNull(state);
        assertEquals(10000.0, state.getBudget());
        assertEquals(0, state.getPopulation());
        assertEquals(0.0, state.getPollution());
    }

    @Test
    void cityStateHoldsSatisfactionIndices() {
        var indices = engine.getCityState().getIndices();
        assertNotNull(indices);
        assertTrue(indices.getJobs() >= 0 && indices.getJobs() <= 100);
        assertTrue(indices.getHealth() >= 0 && indices.getHealth() <= 100);
        assertTrue(indices.getSafety() >= 0 && indices.getSafety() <= 100);
    }

    @Test
    void happinessDerivedFromHealthAndSafety() {
        var state = engine.getCityState();
        double expectedHappiness = 0.6 * state.getIndices().getHealth()
                + 0.4 * state.getIndices().getSafety();
        assertEquals(expectedHappiness, state.getHappiness(), 0.001);
    }

    @Test
    void populationGrowthRateDerivedFromJobs() {
        var state = engine.getCityState();
        double expectedRate = state.getIndices().getJobs() / 5000.0;
        assertEquals(expectedRate, state.getPopulationGrowthRate(), 0.0001);
    }

    @Test
    void buildingsUpdateCityStateNotEachOther() {
        // After a tick, CityState metrics change but buildings don't reference each other
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.INDUSTRIAL, 5, 6);
        engine.placeBuilding(BuildingType.PARK, 4, 5);
        engine.nextTick();
        // Verify state has been updated through CityState accessors
        assertTrue(engine.getCityState().getPollution() > 0);
        assertTrue(engine.getCityState().getIndices().getJobs() > 50);
    }

    // ---- US-13: Manage City Resources (Electricity and Water) ----

    @Test
    void powerPlantProducesElectricity() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.POWER_PLANT, 5, 6);
        engine.nextTick();
        assertTrue(engine.getCityState().getElectricitySupply() > 0,
                "Power plant should produce electricity");
    }

    @Test
    void waterTowerProducesWater() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.WATER_TOWER, 5, 6);
        engine.nextTick();
        assertTrue(engine.getCityState().getWaterSupply() > 0,
                "Water tower should produce water");
    }

    @Test
    void residentialConsumesElectricityAndWater() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 5, 6);
        engine.nextTick();
        assertTrue(engine.getCityState().getElectricityDemand() > 0);
        assertTrue(engine.getCityState().getWaterDemand() > 0);
    }

    @Test
    void industrialConsumesElectricityAndWater() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.INDUSTRIAL, 5, 6);
        engine.nextTick();
        assertTrue(engine.getCityState().getElectricityDemand() > 0);
        assertTrue(engine.getCityState().getWaterDemand() > 0);
    }

    @Test
    void resourceDeficitLoggedInEventLog() {
        // Place consumers without producers → deficit
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 5, 6);
        engine.nextTick();
        var log = engine.getEventLog();
        assertTrue(log.stream().anyMatch(e -> e.contains("electricity")),
                "Electricity deficit should be logged");
        assertTrue(log.stream().anyMatch(e -> e.contains("water")),
                "Water deficit should be logged");
    }

    /* test for the distance from water towers and power plants to residential cells */
    @Test
    void waterTowerDistanceViolationNotLogged() {
        // Place a residential cell with power available nearby but the water tower is outside the configured radius.
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.ROAD, 0, 0);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 5, 6);
        engine.placeBuilding(BuildingType.POWER_PLANT, 4, 5);
        engine.placeBuilding(BuildingType.WATER_TOWER, 0, 1);
        engine.nextTick();

        var log = engine.getEventLog();
        assertTrue(log.stream().noneMatch(e -> e.contains("Growth rule violation")),
            "Growth rule violations should not be logged in event log");
    }

    @Test
    void sufficientResourcesNoDeficitLogged() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.POWER_PLANT, 5, 6);
        engine.placeBuilding(BuildingType.WATER_TOWER, 4, 5);
        engine.nextTick();
        var log = engine.getEventLog();
        assertTrue(log.stream().noneMatch(e -> e.contains("deficit")),
                "No deficit should be logged when supply meets demand");
    }

    @Test
    void resourcesResetEachTick() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.POWER_PLANT, 5, 6);
        engine.nextTick();
        double supplyTick1 = engine.getCityState().getElectricitySupply();
        engine.nextTick();
        double supplyTick2 = engine.getCityState().getElectricitySupply();
        assertEquals(supplyTick1, supplyTick2, 0.001,
                "Resource levels should be recomputed fresh each tick");
    }

    // ---- US-15: Citizen Satisfaction Indices & Causal Chain ----

    @Test
    void factoriesIncreaseJobsDecreaseHealth() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        double jobsBefore = engine.getCityState().getIndices().getJobs();
        double healthBefore = engine.getCityState().getIndices().getHealth();
        engine.placeBuilding(BuildingType.INDUSTRIAL, 5, 6);
        engine.nextTick();
        assertTrue(engine.getCityState().getIndices().getJobs() > jobsBefore,
                "Factories should increase Jobs");
        assertTrue(engine.getCityState().getIndices().getHealth() < healthBefore,
                "Factories should decrease Health");
    }

    @Test
    void parksIncreaseHealthAndSafety() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        double healthBefore = engine.getCityState().getIndices().getHealth();
        double safetyBefore = engine.getCityState().getIndices().getSafety();
        engine.placeBuilding(BuildingType.PARK, 5, 6);
        engine.nextTick();
        assertTrue(engine.getCityState().getIndices().getHealth() > healthBefore,
                "Parks should increase Health");
        assertTrue(engine.getCityState().getIndices().getSafety() > safetyBefore,
                "Parks should increase Safety");
    }

    @Test
    void shopsIncreaseJobsAndHealth() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        double jobsBefore = engine.getCityState().getIndices().getJobs();
        double healthBefore = engine.getCityState().getIndices().getHealth();
        engine.placeBuilding(BuildingType.COMMERCIAL, 5, 6);
        engine.nextTick();
        assertTrue(engine.getCityState().getIndices().getJobs() > jobsBefore,
                "Shops should increase Jobs");
        assertTrue(engine.getCityState().getIndices().getHealth() > healthBefore,
                "Shops should increase Health");
    }

    @Test
    void industrialPolicyBoostsJobsPerTick() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.activatePolicy(new IndustrialExpansionPolicy());
        double jobsBefore = engine.getCityState().getIndices().getJobs();
        engine.nextTick();
        assertTrue(engine.getCityState().getIndices().getJobs() > jobsBefore,
                "Industrial policy should boost Jobs per tick");
    }

    @Test
    void environmentalPolicyBoostsHealthAndSafetyPerTick() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.activatePolicy(new EnvironmentalTaxPolicy());
        double healthBefore = engine.getCityState().getIndices().getHealth();
        double safetyBefore = engine.getCityState().getIndices().getSafety();
        engine.nextTick();
        assertTrue(engine.getCityState().getIndices().getHealth() > healthBefore,
                "Environmental policy should boost Health");
        assertTrue(engine.getCityState().getIndices().getSafety() > safetyBefore,
                "Environmental policy should boost Safety");
    }

    @Test
    void populationGrowsWithResidentialPowerAndResources() {
        // Set up: road + residential + power plant + water tower
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.ROAD, 5, 6);
        engine.placeBuilding(BuildingType.ROAD, 5, 7);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 4, 5);
        engine.placeBuilding(BuildingType.POWER_PLANT, 4, 6);
        engine.placeBuilding(BuildingType.WATER_TOWER, 4, 7);

        int popBefore = engine.getCityState().getPopulation();
        engine.nextTick();
        assertTrue(engine.getCityState().getPopulation() > popBefore,
                "Population should grow when residential has power and water");
    }

    @Test
    void populationDoesNotGrowWithoutPowerPlant() {
        // Residential without power plant
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 5, 6);
        engine.placeBuilding(BuildingType.WATER_TOWER, 4, 5);
        engine.nextTick();
        assertEquals(0, engine.getCityState().getPopulation(),
                "Population should NOT grow without power plant in radius");
    }

    @Test
    void populationDoesNotGrowWithResourceDeficit() {
        // Residential with power plant but no water tower → water deficit
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 5, 6);
        engine.placeBuilding(BuildingType.POWER_PLANT, 4, 5);
        engine.nextTick();
        assertEquals(0, engine.getCityState().getPopulation(),
                "Population should NOT grow when water deficit exists");
    }

    @Test
    void causalChainEndToEnd_twoBuildings_twoTicks() {
        // Verify the full chain: buildings → indices → happiness/population
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.ROAD, 5, 6);
        engine.placeBuilding(BuildingType.ROAD, 5, 7);
        engine.placeBuilding(BuildingType.ROAD, 5, 8);
        engine.placeBuilding(BuildingType.INDUSTRIAL, 4, 5);
        engine.placeBuilding(BuildingType.PARK, 4, 6);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 4, 7);
        engine.placeBuilding(BuildingType.POWER_PLANT, 4, 8);
        engine.placeBuilding(BuildingType.WATER_TOWER, 5, 9);

        engine.nextTick();
        // After tick 1: indices affected, population may grow
        var state = engine.getCityState();
        assertEquals(1, state.getCurrentTick());
        // Jobs should have increased (industrial + default)
        assertTrue(state.getIndices().getJobs() > 50.0);
        // Happiness is derived
        double expectedHappiness = 0.6 * state.getIndices().getHealth()
                + 0.4 * state.getIndices().getSafety();
        assertEquals(expectedHappiness, state.getHappiness(), 0.001);

        engine.nextTick();
        assertEquals(2, state.getCurrentTick());
        // Population should grow by tick 2 if resources are sufficient
        assertTrue(state.getPopulation() > 0,
                "Population should grow after 2 ticks with all infrastructure");
    }

    @Test
    void causalChainWithPolicySwitch() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.INDUSTRIAL, 5, 6);

        // Tick with industrial policy
        engine.activatePolicy(new IndustrialExpansionPolicy());
        engine.nextTick();
        double jobsAfterIndustrial = engine.getCityState().getIndices().getJobs();

        // Switch to environmental policy
        engine.activatePolicy(new EnvironmentalTaxPolicy());
        engine.nextTick();
        double healthAfterEnvironmental = engine.getCityState().getIndices().getHealth();

        // Jobs should be high (industrial building + industrial policy for 1 tick)
        assertTrue(jobsAfterIndustrial > 50.0);
        // Health should still have received environmental boost
        assertTrue(healthAfterEnvironmental > 50.0 - 1.0, // industrial decreases health by 1
                "Environmental policy should counteract health loss");
    }

    // ---- US-05: Deterministic Tick Update Order ----

    @Test
    void tickUpdateOrderIsDeterministic() {
        // Run same setup twice, verify identical results
        SimulationEngine engine1 = new SimulationEngine(20, 20, 10000.0);
        SimulationEngine engine2 = new SimulationEngine(20, 20, 10000.0);
        engine1.setRandomEventsEnabled(false);
        engine2.setRandomEventsEnabled(false);

        for (var e : new SimulationEngine[]{engine1, engine2}) {
            e.placeBuilding(BuildingType.ROAD, 5, 5);
            e.placeBuilding(BuildingType.ROAD, 5, 6);
            e.placeBuilding(BuildingType.INDUSTRIAL, 4, 5);
            e.placeBuilding(BuildingType.PARK, 4, 6);
            e.activatePolicy(new IndustrialExpansionPolicy());
            e.nextTick();
        }

        assertEquals(engine1.getCityState().getBudget(), engine2.getCityState().getBudget());
        assertEquals(engine1.getCityState().getPollution(), engine2.getCityState().getPollution());
        assertEquals(engine1.getCityState().getPopulation(), engine2.getCityState().getPopulation());
        assertEquals(engine1.getCityState().getIndices().getJobs(),
                engine2.getCityState().getIndices().getJobs());
    }

    @Test
    void policyAppliedAfterBuildingEffects() {
        // Without policy, only industrial effect
        SimulationEngine noPolicyEngine = new SimulationEngine(20, 20, 10000.0);
        noPolicyEngine.setRandomEventsEnabled(false);
        noPolicyEngine.placeBuilding(BuildingType.ROAD, 5, 5);
        noPolicyEngine.placeBuilding(BuildingType.INDUSTRIAL, 5, 6);
        noPolicyEngine.nextTick();
        double jobsNoPolicy = noPolicyEngine.getCityState().getIndices().getJobs();

        // With policy, industrial effect + policy boost
        SimulationEngine policyEngine = new SimulationEngine(20, 20, 10000.0);
        policyEngine.setRandomEventsEnabled(false);
        policyEngine.placeBuilding(BuildingType.ROAD, 5, 5);
        policyEngine.placeBuilding(BuildingType.INDUSTRIAL, 5, 6);
        policyEngine.activatePolicy(new IndustrialExpansionPolicy());
        policyEngine.nextTick();
        double jobsWithPolicy = policyEngine.getCityState().getIndices().getJobs();

        assertTrue(jobsWithPolicy > jobsNoPolicy,
                "Policy should add its effect on top of building effects");
    }

    @Test
    void observersNotifiedAfterFullUpdate() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.INDUSTRIAL, 5, 6);

        double[] budgetAtNotification = {0};
        int[] tickAtNotification = {-1};
        engine.getCityState().registerObserver(s -> {
            budgetAtNotification[0] = s.getBudget();
            tickAtNotification[0] = s.getCurrentTick();
        });

        engine.nextTick();
        // Observer should see tick=1 (incremented before notification)
        assertEquals(1, tickAtNotification[0]);
        // Budget should include industrial income (observer sees final state)
        assertTrue(budgetAtNotification[0] > 0);
    }

    // ---- US-06: Spatial Growth and Resource Rule Enforcement ----

    @Test
    void noPowerPlantBlocksGrowthWithoutLogging() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 5, 6);
        engine.placeBuilding(BuildingType.WATER_TOWER, 4, 5);
        engine.nextTick();
        var log = engine.getEventLog();
        assertTrue(log.stream().noneMatch(e -> e.contains("Rule violation")),
                "Rule violations should not appear in event log");
        assertEquals(0, engine.getCityState().getPopulation(),
                "Population should not grow without power plant");
    }

    @Test
    void resourceDeficitBlocksGrowthWithoutLogging() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 5, 6);
        engine.placeBuilding(BuildingType.POWER_PLANT, 4, 5);
        // No water tower → water deficit, but residential has power in radius
        engine.nextTick();
        var log = engine.getEventLog();
        assertTrue(log.stream().noneMatch(e -> e.contains("Rule violation")),
                "Rule violations should not appear in event log");
    }

    @Test
    void multipleResidentialCellsCheckedIndividually() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.ROAD, 5, 6);
        engine.placeBuilding(BuildingType.ROAD, 5, 7);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 4, 5); // near power plant
        engine.placeBuilding(BuildingType.RESIDENTIAL, 4, 7); // far from power plant (distance=4 from PP)
        engine.placeBuilding(BuildingType.POWER_PLANT, 4, 6);
        engine.placeBuilding(BuildingType.WATER_TOWER, 6, 5);
        engine.nextTick();

        // Cell (4,5) has power within radius 3 — should grow
        // Cell (4,7) also has power within radius 3 (distance to (4,6) = 1) — should grow too
        // Both should grow since both are within radius of the power plant
        assertTrue(engine.getCityState().getPopulation() > 0);
    }

    @Test
    void residentialFarFromPowerPlantBlockedWhileNearbyGrows() {
        // Place power plant at (4,6), residential at (4,5) and (4,15)
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.ROAD, 5, 6);
        engine.placeBuilding(BuildingType.ROAD, 5, 14);
        engine.placeBuilding(BuildingType.ROAD, 5, 15);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 4, 5);  // within radius of PP
        engine.placeBuilding(BuildingType.RESIDENTIAL, 4, 15); // far from PP (distance=9)
        engine.placeBuilding(BuildingType.POWER_PLANT, 4, 6);
        engine.placeBuilding(BuildingType.WATER_TOWER, 6, 5);
        engine.nextTick();

        // Population should still grow because (4,5) is eligible
        assertTrue(engine.getCityState().getPopulation() > 0,
                "Population should grow from the residential cell near the power plant");
    }

    @Test
    void rulesCheckedEveryTick() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 5, 6);
        engine.placeBuilding(BuildingType.WATER_TOWER, 4, 5);
        // Tick 1: no power plant → no growth
        engine.nextTick();
        assertEquals(0, engine.getCityState().getPopulation());

        // Tick 2: still no power plant → still no growth
        engine.nextTick();
        assertEquals(0, engine.getCityState().getPopulation(),
                "Rules should be re-evaluated every tick, blocking growth without power plant");
    }

    // ---- US-07: Strategy Pattern – Activate City Policies ----

    @Test
    void deactivatePolicyClearsActivePolicy() {
        engine.activatePolicy(new IndustrialExpansionPolicy());
        assertNotNull(engine.getActivePolicy());
        engine.deactivatePolicy();
        assertNull(engine.getActivePolicy(),
                "After deactivation, no policy should be active");
    }

    @Test
    void deactivatedPolicyDoesNotAffectNextTick() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.activatePolicy(new IndustrialExpansionPolicy());
        engine.nextTick();
        double jobsAfterPolicy = engine.getCityState().getIndices().getJobs();

        engine.deactivatePolicy();
        engine.nextTick();
        double jobsAfterDeactivation = engine.getCityState().getIndices().getJobs();

        // Jobs should not increase further from policy (only building effects)
        // With active policy tick 1: jobs went up by building+policy.
        // Without policy tick 2: jobs should increase less (no policy boost)
        assertTrue(jobsAfterDeactivation - jobsAfterPolicy < jobsAfterPolicy - 50.0,
                "Jobs increase should be smaller without policy than with it");
    }

    @Test
    void policySwitchTakeEffectFromNextTick() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.INDUSTRIAL, 5, 6);

        // Activate industrial, run tick
        engine.activatePolicy(new IndustrialExpansionPolicy());
        engine.nextTick();
        double pollutionAfterIndustrial = engine.getCityState().getPollution();

        // Switch to environmental, run tick — pollution should decrease
        engine.activatePolicy(new EnvironmentalTaxPolicy());
        engine.nextTick();
        double pollutionAfterEnvironmental = engine.getCityState().getPollution();

        assertTrue(pollutionAfterEnvironmental < pollutionAfterIndustrial + 13.0,
                "Environmental Tax should reduce pollution growth compared to Industrial Expansion");
    }

    @Test
    void policyEventLoggedDuringTick() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.activatePolicy(new IndustrialExpansionPolicy());
        engine.nextTick();
        assertTrue(engine.getEventLog().stream()
                        .anyMatch(e -> e.contains("Policy applied: Industrial Expansion")),
                "Event log should record which policy was applied");
    }

    @Test
    void noPolicyEventWhenNoPolicyActive() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.nextTick();
        assertTrue(engine.getEventLog().stream()
                        .noneMatch(e -> e.contains("Policy applied")),
                "Event log should not contain policy entry when no policy is active");
    }

    @Test
    void onlyOnePolicyActiveAtATime() {
        engine.activatePolicy(new IndustrialExpansionPolicy());
        assertEquals("Industrial Expansion", engine.getActivePolicy().getName());

        engine.activatePolicy(new EnvironmentalTaxPolicy());
        assertEquals("Environmental Tax", engine.getActivePolicy().getName(),
                "Activating a new policy should replace the previous one");
    }

    @Test
    void customPolicyWorksWithEngineViaInterface() {
        // Open/Closed Principle: new policy without modifying engine
        CityPolicy customPolicy = new CityPolicy() {
            @Override
            public void applyPolicy(CityState s) {
                s.updateIndices(10.0, 10.0, 10.0);
                s.updateBudget(500.0);
            }
            @Override
            public String getName() { return "Boom Town"; }
        };

        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.activatePolicy(customPolicy);
        double jobsBefore = engine.getCityState().getIndices().getJobs();
        engine.nextTick();
        assertEquals(jobsBefore + 10.0, engine.getCityState().getIndices().getJobs(), 0.001,
                "Custom policy should integrate with engine via CityPolicy interface");
        assertTrue(engine.getEventLog().stream()
                        .anyMatch(e -> e.contains("Policy applied: Boom Town")),
                "Custom policy name should appear in event log");
    }

    @Test
    void policyAffectsDerivedHappinessThroughTick() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        double happinessBefore = engine.getCityState().getHappiness();

        engine.activatePolicy(new EnvironmentalTaxPolicy());
        engine.nextTick();
        double happinessAfter = engine.getCityState().getHappiness();
        assertTrue(happinessAfter > happinessBefore,
                "Environmental policy should increase Happiness (derived from Health+Safety)");
    }

    // ---- US-14: Dynamic Random Events ----

    @Test
    void engineRegistersFiveDefaultEvents() {
        List<RandomEvent> events = engine.getRegisteredEvents();
        assertEquals(6, events.size());
        assertTrue(events.stream().anyMatch(e -> e.getName().equals("Fire")));
        assertTrue(events.stream().anyMatch(e -> e.getName().equals("Economic Crash")));
        assertTrue(events.stream().anyMatch(e -> e.getName().equals("Heatwave")));
        assertTrue(events.stream().anyMatch(e -> e.getName().equals("Robbery")));
        assertTrue(events.stream().anyMatch(e -> e.getName().equals("Terrorist Attack")));
        assertTrue(events.stream().anyMatch(e -> e.getName().equals("Bank Loan")));
    }

    @Test
    void randomEventsCanBeDisabled() {
        engine.setRandomEventsEnabled(false);
        assertFalse(engine.isRandomEventsEnabled());
    }

    @Test
    void disabledEventsDoNotTrigger() {
        engine.setRandomEventsEnabled(false);
        // Register a guaranteed event (probability = 1.0)
        engine.registerEvent(new FireEvent(1.0));
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 5, 6);
        engine.nextTick();
        // Residential should still be there because events are disabled
        assertFalse(engine.getCityGrid().getCell(5, 6).isEmpty());
    }

    @Test
    void guaranteedFireEventDestroysBuildingDuringTick() {
        engine = new SimulationEngine(10, 10, 50000.0);
        engine.setRandomEventsEnabled(false); // disable defaults temporarily
        engine.placeBuilding(BuildingType.ROAD, 0, 0);
        engine.placeBuilding(BuildingType.ROAD, 0, 1);
        engine.placeBuilding(BuildingType.ROAD, 0, 2);
        engine.placeBuilding(BuildingType.ROAD, 0, 3);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 1, 0);
        engine.placeBuilding(BuildingType.POWER_PLANT, 1, 1);
        engine.placeBuilding(BuildingType.WATER_TOWER, 1, 2);
        // Extra commercial: not a last-of-kind critical building, guaranteed to be burnable
        engine.placeBuilding(BuildingType.COMMERCIAL, 1, 3);

        // Re-enable with only guaranteed fire
        engine.setRandomEventsEnabled(true);
        engine.registerEvent(new FireEvent(1.0));
        int buildingsBefore = engine.getCityGrid().getOccupiedCells().size();
        engine.nextTick();
        int buildingsAfter = engine.getCityGrid().getOccupiedCells().size();
        assertTrue(buildingsAfter < buildingsBefore,
                "Guaranteed fire should destroy at least one building");
    }

    @Test
    void eventLogContainsRandomEventMessages() {
        engine = new SimulationEngine(10, 10, 50000.0);
        engine.setRandomEventsEnabled(false);
        engine.placeBuilding(BuildingType.ROAD, 0, 0);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 0, 1);
        engine.setRandomEventsEnabled(true);
        engine.registerEvent(new FireEvent(1.0));
        engine.nextTick();
        assertTrue(engine.getEventLog().stream().anyMatch(e -> e.contains("Fire")),
                "Event log should contain Fire event message");
    }

    @Test
    void registerCustomEventViaInterface() {
        RandomEvent custom = new RandomEvent() {
            @Override public String getName() { return "Earthquake"; }
            @Override public double getProbability() { return 0.5; }
            @Override public List<String> apply(CityState s, citylogic.domain.CityGrid g) {
                s.updateBudget(-1000);
                return List.of("Event [Earthquake]: damage!");
            }
        };
        engine.registerEvent(custom);
        assertEquals(7, engine.getRegisteredEvents().size());
    }

    // ---- US-09: StatusLogger Integration ----

    @Test
    void engineHasStatusLogger() {
        assertNotNull(engine.getStatusLogger());
    }

    @Test
    void statusLoggerRecordsDeltasAfterTick() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.INDUSTRIAL, 5, 6);
        engine.nextTick(); // baseline + tick 1
        engine.nextTick(); // tick 2 — deltas computed

        StatusLogger logger = engine.getStatusLogger();
        assertFalse(logger.getRecordedTicks().isEmpty(),
                "StatusLogger should have recorded at least one tick");
    }

    @Test
    void statusLoggerReceivesEventLogEntries() {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 5, 6);
        engine.placeBuilding(BuildingType.POWER_PLANT, 4, 5);
        // No water tower → resource deficit logged
        engine.nextTick();
        engine.nextTick();

        StatusLogger logger = engine.getStatusLogger();
        List<String> log = logger.getLatestLog();
        assertTrue(log.stream().anyMatch(e -> e.contains("deficit") || e.contains("deltas")),
                "StatusLogger should contain engine event entries");
    }

    // ---- Population/Residential Ratio Limit ----

    @Test
    void demolishResidentialBlockedWhenRatioExceeded() {
        engine = new SimulationEngine(10, 10, 50000.0);
        engine.placeBuilding(BuildingType.ROAD, 0, 0);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 0, 1);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 1, 0);
        // Set population high enough that removing one residential would exceed ratio
        // 2 residential, removing 1 → ratio = population/1 must be > 50
        engine.getCityState().setPopulation(60);
        // Demolishing one residential → 60/1 = 60 > MAX_POPULATION_PER_RESIDENTIAL (50)
        assertThrows(PlacementException.class, () -> engine.demolishBuilding(0, 1));
    }

    @Test
    void demolishResidentialAllowedWhenRatioWithinLimit() {
        engine = new SimulationEngine(10, 10, 50000.0);
        engine.placeBuilding(BuildingType.ROAD, 0, 0);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 0, 1);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 1, 0);
        // 2 residential, removing 1 → ratio = 40/1 = 40 ≤ 50
        engine.getCityState().setPopulation(40);
        // Should not throw
        engine.demolishBuilding(0, 1);
        assertTrue(engine.getCityGrid().getCell(0, 1).isEmpty());
    }

    @Test
    void safeDemolishResidentialBlockedWhenRatioExceeded() {
        engine = new SimulationEngine(10, 10, 50000.0);
        engine.placeBuilding(BuildingType.ROAD, 0, 0);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 0, 1);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 1, 0);
        engine.getCityState().setPopulation(60);
        assertThrows(PlacementException.class, () -> engine.safeDemolish(0, 1));
    }

    @Test
    void canDemolishReturnsReasonWhenRatioExceeded() {
        engine = new SimulationEngine(10, 10, 50000.0);
        engine.placeBuilding(BuildingType.ROAD, 0, 0);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 0, 1);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 1, 0);
        engine.getCityState().setPopulation(60);
        String reason = engine.canDemolish(0, 1);
        assertNotNull(reason);
        assertTrue(reason.contains("population/residential ratio"));
    }

    @Test
    void demolishNonResidentialUnaffectedByRatioCheck() {
        engine = new SimulationEngine(10, 10, 50000.0);
        engine.placeBuilding(BuildingType.ROAD, 0, 0);
        engine.placeBuilding(BuildingType.ROAD, 0, 1);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 1, 0);
        engine.placeBuilding(BuildingType.COMMERCIAL, 1, 1);
        engine.getCityState().setPopulation(100);
        // Demolishing a commercial building should not be blocked by residential ratio
        engine.demolishBuilding(1, 1);
        assertTrue(engine.getCityGrid().getCell(1, 1).isEmpty());
    }
}
