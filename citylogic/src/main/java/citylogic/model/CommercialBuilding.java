package citylogic.model;

import citylogic.domain.CityState;

/**
 * A commercial building (shop).
 * Contributes positively to the Jobs and Health indices per tick.
 */
public class CommercialBuilding extends Building {

    private static final double COST = 600.0;
    private static final double REFUND_RATE = 0.5;
    private static final double ELEC_CONSUMPTION = 3.0;
    private static final double WATER_CONSUMPTION = 1.0;

    private static final double INCOME_PER_TICK = 80.0;
    private static final double JOBS_DELTA = 2.0;
    private static final double HEALTH_DELTA = 1.0;
    private static final double SAFETY_DELTA = 0.8;

    private final double revenueRate;

    public CommercialBuilding() {
        super(BuildingType.COMMERCIAL, COST, REFUND_RATE, ELEC_CONSUMPTION, WATER_CONSUMPTION);
        this.revenueRate = INCOME_PER_TICK;
    }

    @Override
    public void applyTickEffect(CityState state) {
        state.updateBudget(INCOME_PER_TICK);
        state.addElectricityDemand(electricityConsumption);
        state.addWaterDemand(waterConsumption);
        state.updateIndices(JOBS_DELTA, HEALTH_DELTA, SAFETY_DELTA);
    }

    public double getRevenueRate() {
        return revenueRate;
    }
}
