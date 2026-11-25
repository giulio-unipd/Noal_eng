package citylogic.factory;

import citylogic.model.*;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Factory Pattern (GoF) with registry: creates Building instances based on BuildingType.
 * The engine depends only on the abstract Building class — new building types
 * can be added by calling {@link #register(BuildingType, Supplier)} without modifying
 * this class or the engine (Open/Closed Principle).
 */
public class BuildingFactory {

    private final Map<BuildingType, Supplier<Building>> registry = new EnumMap<>(BuildingType.class);

    /**
     * Creates a factory pre-loaded with all standard building types.
     */
    public BuildingFactory() {
        register(BuildingType.RESIDENTIAL, ResidentialBuilding::new);
        register(BuildingType.INDUSTRIAL, IndustrialBuilding::new);
        register(BuildingType.COMMERCIAL, CommercialBuilding::new);
        register(BuildingType.POWER_PLANT, PowerPlant::new);
        register(BuildingType.WATER_TOWER, WaterTower::new);
        register(BuildingType.PARK, Park::new);
        register(BuildingType.ROAD, Road::new);
    }

    /**
     * Registers a new building type with its constructor.
     * Allows extending the factory without modifying existing code.
     *
     * @param type     the building type key
     * @param supplier a supplier that creates a new instance of the building
     */
    public void register(BuildingType type, Supplier<Building> supplier) {
        registry.put(type, supplier);
    }

    /**
     * Creates and returns a new Building of the specified type.
     *
     * @param type the type of building to create
     * @return a new Building instance
     * @throws IllegalArgumentException if the type is not registered
     */
    public Building createBuilding(BuildingType type) {
        Supplier<Building> supplier = registry.get(type);
        if (supplier == null) {
            throw new IllegalArgumentException("No builder registered for type: " + type);
        }
        return supplier.get();
    }
}
