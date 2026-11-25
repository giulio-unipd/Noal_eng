package citylogic.persistence;

import citylogic.domain.CityGrid;
import citylogic.domain.CityState;
import citylogic.domain.GridCell;
import citylogic.factory.BuildingFactory;
import citylogic.model.Building;
import citylogic.policy.CityPolicy;
import citylogic.policy.EnvironmentalTaxPolicy;
import citylogic.policy.IndustrialExpansionPolicy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Handles saving and loading the full simulation state to/from JSON files
 * using Jackson Databind (US-10, US-11).
 * <p>
 * Converts between domain objects and {@link CitySnapshot} DTOs to keep
 * persistence concerns separated from domain logic (Clean Architecture).
 */
public class PersistenceManager {

    private final ObjectMapper objectMapper;
    private final BuildingFactory factory;

    /** Maps policy names to policy instances for deserialization. */
    private static final Map<String, CityPolicy> POLICY_REGISTRY = Map.of(
            "Industrial Expansion", new IndustrialExpansionPolicy(),
            "Environmental Tax", new EnvironmentalTaxPolicy()
    );

    public PersistenceManager() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
        this.factory = new BuildingFactory();
    }

    /**
     * Creates a CitySnapshot from the current engine state.
     *
     * @param grid         the current city grid
     * @param cityState    the current city state
     * @param activePolicy the currently active policy (may be null)
     * @return a serializable snapshot
     */
    public CitySnapshot createSnapshot(CityGrid grid, CityState cityState, CityPolicy activePolicy) {
        CitySnapshot snapshot = new CitySnapshot();
        snapshot.setGridWidth(grid.getWidth());
        snapshot.setGridHeight(grid.getHeight());
        snapshot.setBudget(cityState.getBudget());
        snapshot.setPopulation(cityState.getPopulation());
        snapshot.setPollution(cityState.getPollution());
        snapshot.setJobs(cityState.getIndices().getJobs());
        snapshot.setHealth(cityState.getIndices().getHealth());
        snapshot.setSafety(cityState.getIndices().getSafety());
        snapshot.setCurrentTick(cityState.getCurrentTick());
        snapshot.setActivePolicyName(activePolicy != null ? activePolicy.getName() : null);

        List<GridCellDto> cellDtos = new ArrayList<>();
        for (GridCell cell : grid.getOccupiedCells()) {
            cellDtos.add(new GridCellDto(
                    cell.getRow(), cell.getCol(), cell.getOccupant().getType()));
        }
        snapshot.setCells(cellDtos);

        return snapshot;
    }

    /**
     * Saves the current simulation state to a JSON file (US-10).
     *
     * @param filePath     path to the target JSON file
     * @param grid         the current city grid
     * @param cityState    the current city state
     * @param activePolicy the currently active policy (may be null)
     * @throws IOException if writing fails
     */
    public void save(String filePath, CityGrid grid, CityState cityState,
                     CityPolicy activePolicy) throws IOException {
        CitySnapshot snapshot = createSnapshot(grid, cityState, activePolicy);
        objectMapper.writeValue(new File(filePath), snapshot);
    }

    /**
     * Loads a simulation state from a JSON file (US-11).
     *
     * @param filePath path to the JSON file
     * @return the deserialized snapshot
     * @throws IOException if reading or parsing fails
     */
    public CitySnapshot load(String filePath) throws IOException {
        return objectMapper.readValue(new File(filePath), CitySnapshot.class);
    }

    /**
     * Restores domain objects from a loaded snapshot.
     * Reconstructs the grid, city state, and active policy.
     *
     * @param snapshot the loaded snapshot
     * @return a fully restored {@link RestoredState}
     */
    public RestoredState restore(CitySnapshot snapshot) {
        CityGrid grid = new CityGrid(snapshot.getGridWidth(), snapshot.getGridHeight());
        CityState cityState = new CityState(snapshot.getBudget());

        // Restore metrics
        cityState.setPopulation(snapshot.getPopulation());
        cityState.setPollution(snapshot.getPollution());
        cityState.setCurrentTick(snapshot.getCurrentTick());

        // Restore satisfaction indices
        cityState.getIndices().setJobs(snapshot.getJobs());
        cityState.getIndices().setHealth(snapshot.getHealth());
        cityState.getIndices().setSafety(snapshot.getSafety());

        // Restore buildings on grid
        if (snapshot.getCells() != null) {
            for (GridCellDto cellDto : snapshot.getCells()) {
                Building building = factory.createBuilding(cellDto.getBuildingType());
                grid.getCell(cellDto.getRow(), cellDto.getCol()).setOccupant(building);
            }
        }

        // Restore active policy
        CityPolicy policy = null;
        if (snapshot.getActivePolicyName() != null) {
            policy = POLICY_REGISTRY.get(snapshot.getActivePolicyName());
        }

        return new RestoredState(grid, cityState, policy);
    }

    /**
     * Holds the reconstructed domain objects after loading.
     */
    public static class RestoredState {
        private final CityGrid grid;
        private final CityState cityState;
        private final CityPolicy activePolicy;

        public RestoredState(CityGrid grid, CityState cityState, CityPolicy activePolicy) {
            this.grid = grid;
            this.cityState = cityState;
            this.activePolicy = activePolicy;
        }

        public CityGrid getGrid() { return grid; }
        public CityState getCityState() { return cityState; }
        public CityPolicy getActivePolicy() { return activePolicy; }
    }
}
