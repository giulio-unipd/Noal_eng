package citylogic.model;

import citylogic.domain.CityState;

/**
 * A water tower that produces water each tick.
 */
public class WaterTower extends Building {

    private static final double COST = 1500.0;
    private static final double REFUND_RATE = 0.3;
    private static final double ELEC_CONSUMPTION = 1.0;
    private static final double WATER_CONSUMPTION = 0.0;

    private static final double WATER_PRODUCTION = 20.0;
    private static final double MAINTENANCE_COST = 30.0;

    private final double waterProduction;

    public WaterTower() {
        super(BuildingType.WATER_TOWER, COST, REFUND_RATE, ELEC_CONSUMPTION, WATER_CONSUMPTION);
        this.waterProduction = WATER_PRODUCTION;
    }

    @Override
    public void applyTickEffect(CityState state) {
        state.addWaterSupply(waterProduction);
        state.addElectricityDemand(electricityConsumption);
        state.updateBudget(-MAINTENANCE_COST);
    }

    public double getWaterProduction() {
        return waterProduction;
    }
}
