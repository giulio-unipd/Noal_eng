package citylogic.persistence;

import citylogic.domain.CityGrid;
import citylogic.domain.CityState;
import citylogic.engine.SimulationEngine;
import citylogic.model.BuildingType;
import citylogic.policy.EnvironmentalTaxPolicy;
import citylogic.policy.IndustrialExpansionPolicy;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PersistenceManager and SimulationEngine save/load (US-10, US-11).
 * Verifies round-trip serialization, data integrity, and error handling.
 */
class PersistenceManagerTest {

    private SimulationEngine engine;
    private Path tempDir;

    @BeforeEach
    void setUp() throws IOException {
        engine = new SimulationEngine(20, 20, 10000.0);
        tempDir = Files.createTempDirectory("citylogic-test");
    }

    @AfterEach
    void tearDown() {
        // Clean up temp files
        File[] files = tempDir.toFile().listFiles();
        if (files != null) {
            for (File f : files) {
                f.delete();
            }
        }
        tempDir.toFile().delete();
    }

    private String tempFile(String name) {
        return tempDir.resolve(name).toString();
    }

    // --- US-10: Save City State ---

    @Test
    void saveCreatesJsonFile() throws IOException {
        String path = tempFile("city.json");
        engine.saveCity(path);
        assertTrue(new File(path).exists(), "JSON file should be created");
    }

    @Test
    void savedFileContainsGridDimensions() throws IOException {
        String path = tempFile("city.json");
        engine.saveCity(path);

        CitySnapshot snapshot = new ObjectMapper().readValue(new File(path), CitySnapshot.class);
        assertEquals(20, snapshot.getGridWidth());
        assertEquals(20, snapshot.getGridHeight());
    }

    @Test
    void savedFileContainsGlobalMetrics() throws IOException {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.INDUSTRIAL, 5, 6);
        engine.nextTick();

        String path = tempFile("city.json");
        engine.saveCity(path);

        CitySnapshot snapshot = new ObjectMapper().readValue(new File(path), CitySnapshot.class);
        assertEquals(engine.getCityState().getBudget(), snapshot.getBudget(), 0.001);
        assertEquals(engine.getCityState().getPopulation(), snapshot.getPopulation());
        assertEquals(engine.getCityState().getPollution(), snapshot.getPollution(), 0.001);
    }

    @Test
    void savedFileContainsSatisfactionIndices() throws IOException {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.PARK, 5, 6);
        engine.nextTick();

        String path = tempFile("city.json");
        engine.saveCity(path);

        CitySnapshot snapshot = new ObjectMapper().readValue(new File(path), CitySnapshot.class);
        assertEquals(engine.getCityState().getIndices().getJobs(), snapshot.getJobs(), 0.001);
        assertEquals(engine.getCityState().getIndices().getHealth(), snapshot.getHealth(), 0.001);
        assertEquals(engine.getCityState().getIndices().getSafety(), snapshot.getSafety(), 0.001);
    }

    @Test
    void savedFileContainsTickNumber() throws IOException {
        engine.nextTick();
        engine.nextTick();
        engine.nextTick();

        String path = tempFile("city.json");
        engine.saveCity(path);

        CitySnapshot snapshot = new ObjectMapper().readValue(new File(path), CitySnapshot.class);
        assertEquals(3, snapshot.getCurrentTick());
    }

    @Test
    void savedFileContainsActivePolicyName() throws IOException {
        engine.activatePolicy(new IndustrialExpansionPolicy());

        String path = tempFile("city.json");
        engine.saveCity(path);

        CitySnapshot snapshot = new ObjectMapper().readValue(new File(path), CitySnapshot.class);
        assertEquals("Industrial Expansion", snapshot.getActivePolicyName());
    }

    @Test
    void savedFileContainsNullPolicyWhenNoneActive() throws IOException {
        String path = tempFile("city.json");
        engine.saveCity(path);

        CitySnapshot snapshot = new ObjectMapper().readValue(new File(path), CitySnapshot.class);
        assertNull(snapshot.getActivePolicyName());
    }

    @Test
    void savedFileContainsOccupiedCells() throws IOException {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 5, 6);
        engine.placeBuilding(BuildingType.POWER_PLANT, 4, 5);

        String path = tempFile("city.json");
        engine.saveCity(path);

        CitySnapshot snapshot = new ObjectMapper().readValue(new File(path), CitySnapshot.class);
        assertEquals(3, snapshot.getCells().size(), "Should serialize 3 occupied cells");
    }

    @Test
    void savedFileIsValidJson() throws IOException {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.INDUSTRIAL, 5, 6);
        engine.activatePolicy(new EnvironmentalTaxPolicy());
        engine.nextTick();

        String path = tempFile("city.json");
        engine.saveCity(path);

        String content = Files.readString(Path.of(path));
        assertDoesNotThrow(() -> new ObjectMapper().readTree(content),
                "File should contain valid JSON");
    }

    // --- US-11: Load City State ---

    @Test
    void loadRestoresGridDimensions() throws IOException {
        String path = tempFile("city.json");
        engine.saveCity(path);

        SimulationEngine loaded = new SimulationEngine();
        loaded.loadCity(path);
        assertEquals(20, loaded.getCityGrid().getWidth());
        assertEquals(20, loaded.getCityGrid().getHeight());
    }

    @Test
    void loadRestoresBuildings() throws IOException {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 5, 6);
        engine.placeBuilding(BuildingType.POWER_PLANT, 4, 5);

        String path = tempFile("city.json");
        engine.saveCity(path);

        SimulationEngine loaded = new SimulationEngine();
        loaded.loadCity(path);

        assertFalse(loaded.getCityGrid().getCell(5, 5).isEmpty());
        assertEquals(BuildingType.ROAD, loaded.getCityGrid().getCell(5, 5).getOccupant().getType());
        assertFalse(loaded.getCityGrid().getCell(5, 6).isEmpty());
        assertEquals(BuildingType.RESIDENTIAL, loaded.getCityGrid().getCell(5, 6).getOccupant().getType());
        assertFalse(loaded.getCityGrid().getCell(4, 5).isEmpty());
        assertEquals(BuildingType.POWER_PLANT, loaded.getCityGrid().getCell(4, 5).getOccupant().getType());
    }

    @Test
    void loadRestoresGlobalMetrics() throws IOException {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.INDUSTRIAL, 5, 6);
        engine.nextTick();

        String path = tempFile("city.json");
        engine.saveCity(path);

        SimulationEngine loaded = new SimulationEngine();
        loaded.loadCity(path);

        assertEquals(engine.getCityState().getBudget(), loaded.getCityState().getBudget(), 0.001);
        assertEquals(engine.getCityState().getPopulation(), loaded.getCityState().getPopulation());
        assertEquals(engine.getCityState().getPollution(), loaded.getCityState().getPollution(), 0.001);
    }

    @Test
    void loadRestoresSatisfactionIndices() throws IOException {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.PARK, 5, 6);
        engine.activatePolicy(new IndustrialExpansionPolicy());
        engine.nextTick();

        String path = tempFile("city.json");
        engine.saveCity(path);

        SimulationEngine loaded = new SimulationEngine();
        loaded.loadCity(path);

        assertEquals(engine.getCityState().getIndices().getJobs(),
                loaded.getCityState().getIndices().getJobs(), 0.001);
        assertEquals(engine.getCityState().getIndices().getHealth(),
                loaded.getCityState().getIndices().getHealth(), 0.001);
        assertEquals(engine.getCityState().getIndices().getSafety(),
                loaded.getCityState().getIndices().getSafety(), 0.001);
    }

    @Test
    void loadRestoresTickNumber() throws IOException {
        engine.nextTick();
        engine.nextTick();
        engine.nextTick();

        String path = tempFile("city.json");
        engine.saveCity(path);

        SimulationEngine loaded = new SimulationEngine();
        loaded.loadCity(path);
        assertEquals(3, loaded.getCityState().getCurrentTick());
    }

    @Test
    void loadRestoresActivePolicy() throws IOException {
        engine.activatePolicy(new EnvironmentalTaxPolicy());

        String path = tempFile("city.json");
        engine.saveCity(path);

        SimulationEngine loaded = new SimulationEngine();
        loaded.loadCity(path);
        assertNotNull(loaded.getActivePolicy());
        assertEquals("Environmental Tax", loaded.getActivePolicy().getName());
    }

    @Test
    void loadRestoresNullPolicyWhenNoneWasActive() throws IOException {
        String path = tempFile("city.json");
        engine.saveCity(path);

        SimulationEngine loaded = new SimulationEngine();
        loaded.loadCity(path);
        assertNull(loaded.getActivePolicy());
    }

    @Test
    void loadedEngineCanContinueSimulation() throws IOException {
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.ROAD, 5, 6);
        engine.placeBuilding(BuildingType.ROAD, 5, 7);
        engine.placeBuilding(BuildingType.INDUSTRIAL, 4, 5);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 4, 6);
        engine.placeBuilding(BuildingType.POWER_PLANT, 4, 7);
        engine.placeBuilding(BuildingType.WATER_TOWER, 6, 5);
        engine.nextTick();

        String path = tempFile("city.json");
        engine.saveCity(path);

        SimulationEngine loaded = new SimulationEngine();
        loaded.loadCity(path);

        int tickBefore = loaded.getCityState().getCurrentTick();
        loaded.nextTick();
        assertEquals(tickBefore + 1, loaded.getCityState().getCurrentTick(),
                "Loaded engine should be immediately operational");
    }

    @Test
    void roundTripPreservesFullState() throws IOException {
        // Build a non-trivial city
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.placeBuilding(BuildingType.ROAD, 5, 6);
        engine.placeBuilding(BuildingType.ROAD, 5, 7);
        engine.placeBuilding(BuildingType.ROAD, 5, 8);
        engine.placeBuilding(BuildingType.INDUSTRIAL, 4, 5);
        engine.placeBuilding(BuildingType.COMMERCIAL, 4, 6);
        engine.placeBuilding(BuildingType.PARK, 4, 7);
        engine.placeBuilding(BuildingType.RESIDENTIAL, 4, 8);
        engine.placeBuilding(BuildingType.POWER_PLANT, 6, 5);
        engine.placeBuilding(BuildingType.WATER_TOWER, 6, 6);
        engine.activatePolicy(new IndustrialExpansionPolicy());
        engine.nextTick();
        engine.nextTick();

        // Save
        String path = tempFile("city.json");
        engine.saveCity(path);

        // Load into fresh engine
        SimulationEngine loaded = new SimulationEngine();
        loaded.loadCity(path);

        // Verify every aspect
        var origState = engine.getCityState();
        var loadedState = loaded.getCityState();
        assertEquals(origState.getBudget(), loadedState.getBudget(), 0.001);
        assertEquals(origState.getPopulation(), loadedState.getPopulation());
        assertEquals(origState.getPollution(), loadedState.getPollution(), 0.001);
        assertEquals(origState.getCurrentTick(), loadedState.getCurrentTick());
        assertEquals(origState.getIndices().getJobs(), loadedState.getIndices().getJobs(), 0.001);
        assertEquals(origState.getIndices().getHealth(), loadedState.getIndices().getHealth(), 0.001);
        assertEquals(origState.getIndices().getSafety(), loadedState.getIndices().getSafety(), 0.001);
        assertEquals(origState.getHappiness(), loadedState.getHappiness(), 0.001);
        assertEquals("Industrial Expansion", loaded.getActivePolicy().getName());

        // Verify grid occupancy
        for (int r = 0; r < 20; r++) {
            for (int c = 0; c < 20; c++) {
                boolean origEmpty = engine.getCityGrid().getCell(r, c).isEmpty();
                boolean loadedEmpty = loaded.getCityGrid().getCell(r, c).isEmpty();
                assertEquals(origEmpty, loadedEmpty, "Cell (" + r + "," + c + ") occupancy mismatch");
                if (!origEmpty) {
                    assertEquals(
                            engine.getCityGrid().getCell(r, c).getOccupant().getType(),
                            loaded.getCityGrid().getCell(r, c).getOccupant().getType(),
                            "Building type mismatch at (" + r + "," + c + ")");
                }
            }
        }
    }

    // --- Error handling ---

    @Test
    void loadMissingFileThrowsIOException() {
        SimulationEngine loaded = new SimulationEngine();
        assertThrows(IOException.class, () -> loaded.loadCity(tempFile("nonexistent.json")),
                "Loading a missing file should throw IOException");
    }

    @Test
    void loadMalformedJsonThrowsIOException() throws IOException {
        Path malformed = tempDir.resolve("bad.json");
        Files.writeString(malformed, "{ this is not valid json }}}");

        SimulationEngine loaded = new SimulationEngine();
        assertThrows(IOException.class, () -> loaded.loadCity(malformed.toString()),
                "Loading malformed JSON should throw IOException");
    }

    @Test
    void loadDoesNotModifyStateOnFailure() throws IOException {
        // Set up some state
        engine.placeBuilding(BuildingType.ROAD, 5, 5);
        engine.nextTick();
        double budgetBefore = engine.getCityState().getBudget();
        int tickBefore = engine.getCityState().getCurrentTick();

        // Attempt to load bad file
        try {
            engine.loadCity(tempFile("nonexistent.json"));
        } catch (IOException ignored) {
            // expected
        }

        // State should be unchanged
        assertEquals(budgetBefore, engine.getCityState().getBudget(), 0.001);
        assertEquals(tickBefore, engine.getCityState().getCurrentTick());
    }

    // --- Snapshot DTO tests ---

    @Test
    void snapshotCreatedWithCorrectCellData() {
        PersistenceManager pm = new PersistenceManager();
        engine.placeBuilding(BuildingType.ROAD, 3, 3);
        engine.placeBuilding(BuildingType.PARK, 3, 4);

        CitySnapshot snapshot = pm.createSnapshot(
                engine.getCityGrid(), engine.getCityState(), null);

        assertEquals(2, snapshot.getCells().size());
        assertTrue(snapshot.getCells().stream()
                .anyMatch(c -> c.getRow() == 3 && c.getCol() == 3
                        && c.getBuildingType() == BuildingType.ROAD));
        assertTrue(snapshot.getCells().stream()
                .anyMatch(c -> c.getRow() == 3 && c.getCol() == 4
                        && c.getBuildingType() == BuildingType.PARK));
    }

    @Test
    void emptyCityRoundTrip() throws IOException {
        String path = tempFile("empty.json");
        engine.saveCity(path);

        SimulationEngine loaded = new SimulationEngine();
        loaded.loadCity(path);

        assertEquals(0, loaded.getCityState().getPopulation());
        assertEquals(10000.0, loaded.getCityState().getBudget(), 0.001);
        assertEquals(0, loaded.getCityState().getCurrentTick());
        assertEquals(0, loaded.getCityGrid().getOccupiedCells().size());
    }
}
