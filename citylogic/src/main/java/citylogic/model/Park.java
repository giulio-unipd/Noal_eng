package citylogic.model;

import citylogic.domain.CityState;

/**
 * A park that increases Health and Safety indices but costs budget per tick.
 */
public class Park extends Building {

    private static final double COST = 300.0;
    private static final double REFUND_RATE = 0.6;
    private static final double ELEC_CONSUMPTION = 0.0;
    private static final double WATER_CONSUMPTION = 0.5;

    private static final double MAINTENANCE_COST = 20.0;
    private static final double HEALTH_DELTA = 2.0;
    private static final double SAFETY_DELTA = 1.5;

    public Park() {
        super(BuildingType.PARK, COST, REFUND_RATE, ELEC_CONSUMPTION, WATER_CONSUMPTION);
    }

    @Override
    public void applyTickEffect(CityState state) {
        state.updateBudget(-MAINTENANCE_COST);
        state.addWaterDemand(waterConsumption);
        state.updateIndices(0, HEALTH_DELTA, SAFETY_DELTA);
    }
}
