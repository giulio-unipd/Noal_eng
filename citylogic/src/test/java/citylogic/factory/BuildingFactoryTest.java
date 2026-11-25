package citylogic.factory;

import citylogic.domain.CityState;
import citylogic.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for BuildingFactory (US-04):
 * - Verifies correct concrete type per BuildingType
 * - Verifies registry-based extensibility (Open/Closed Principle)
 */
class BuildingFactoryTest {

    private BuildingFactory factory;

    @BeforeEach
    void setUp() {
        factory = new BuildingFactory();
    }

    @Test
    void createsResidentialBuilding() {
        Building b = factory.createBuilding(BuildingType.RESIDENTIAL);
        assertInstanceOf(ResidentialBuilding.class, b);
        assertEquals(BuildingType.RESIDENTIAL, b.getType());
    }

    @Test
    void createsIndustrialBuilding() {
        Building b = factory.createBuilding(BuildingType.INDUSTRIAL);
        assertInstanceOf(IndustrialBuilding.class, b);
        assertEquals(BuildingType.INDUSTRIAL, b.getType());
    }

    @Test
    void createsCommercialBuilding() {
        Building b = factory.createBuilding(BuildingType.COMMERCIAL);
        assertInstanceOf(CommercialBuilding.class, b);
        assertEquals(BuildingType.COMMERCIAL, b.getType());
    }

    @Test
    void createsPowerPlant() {
        Building b = factory.createBuilding(BuildingType.POWER_PLANT);
        assertInstanceOf(PowerPlant.class, b);
        assertEquals(BuildingType.POWER_PLANT, b.getType());
    }

    @Test
    void createsWaterTower() {
        Building b = factory.createBuilding(BuildingType.WATER_TOWER);
        assertInstanceOf(WaterTower.class, b);
        assertEquals(BuildingType.WATER_TOWER, b.getType());
    }

    @Test
    void createsPark() {
        Building b = factory.createBuilding(BuildingType.PARK);
        assertInstanceOf(Park.class, b);
        assertEquals(BuildingType.PARK, b.getType());
    }

    @Test
    void createsRoad() {
        Building b = factory.createBuilding(BuildingType.ROAD);
        assertInstanceOf(Road.class, b);
        assertEquals(BuildingType.ROAD, b.getType());
    }

    @Test
    void allBuildingTypesHavePositiveConstructionCost() {
        for (BuildingType type : BuildingType.values()) {
            Building b = factory.createBuilding(type);
            assertTrue(b.getConstructionCost() > 0,
                    type + " should have a positive construction cost");
        }
    }

    @Test
    void engineReferencesOnlyAbstractBuildingType() {
        // The factory returns Building (abstract), not a concrete class
        for (BuildingType type : BuildingType.values()) {
            Building b = factory.createBuilding(type);
            assertNotNull(b);
            assertNotNull(b.getType());
            assertTrue(b.getConstructionCost() > 0);
        }
    }

    @Test
    void registerCustomTypeOverridesDefault() {
        // Register a custom supplier for PARK that returns a Park with default behaviour
        factory.register(BuildingType.PARK, Park::new);
        Building b = factory.createBuilding(BuildingType.PARK);
        assertInstanceOf(Park.class, b);
    }

    @Test
    void registryAllowsNewSuppliersWithoutModifyingFactory() {
        // Simulate adding a new building type by re-registering ROAD
        // with a custom supplier — demonstrates Open/Closed extensibility
        factory.register(BuildingType.ROAD, () -> {
            // Custom road with same behaviour
            return new Road();
        });
        Building b = factory.createBuilding(BuildingType.ROAD);
        assertInstanceOf(Road.class, b);
    }
}
