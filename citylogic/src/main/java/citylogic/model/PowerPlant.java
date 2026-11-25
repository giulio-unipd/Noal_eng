package citylogic.model;

import citylogic.domain.CityState;

/**
 * A power plant that produces electricity each tick.
 */
public class PowerPlant extends Building {

    private static final double COST = 2000.0;
    private static final double REFUND_RATE = 0.3;
    private static final double ELEC_CONSUMPTION = 0.0;
    private static final double WATER_CONSUMPTION = 2.0;

    private static final double ELECTRICITY_PRODUCTION = 30.0;
    private static final double POLLUTION_PER_TICK = 5.0;
    private static final double MAINTENANCE_COST = 50.0;

    private final double electricityProduction;

    public PowerPlant() {
        super(BuildingType.POWER_PLANT, COST, REFUND_RATE, ELEC_CONSUMPTION, WATER_CONSUMPTION);
        this.electricityProduction = ELECTRICITY_PRODUCTION;
    }

    @Override
    public void applyTickEffect(CityState state) {
        state.addElectricitySupply(electricityProduction);
        state.addWaterDemand(waterConsumption);
        state.updateBudget(-MAINTENANCE_COST);
        state.updatePollution(POLLUTION_PER_TICK);
    }

    public double getElectricityProduction() {
        return electricityProduction;
    }
}
