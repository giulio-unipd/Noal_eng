package citylogic.model;

import citylogic.domain.CityState;

/**
 * A road segment. Roads have no per-tick effect but are required
 * for building connectivity.
 */
public class Road extends Building {

    private static final double COST = 50.0;
    private static final double REFUND_RATE = 0.8;
    private static final double ELEC_CONSUMPTION = 0.0;
    private static final double WATER_CONSUMPTION = 0.0;

    public Road() {
        super(BuildingType.ROAD, COST, REFUND_RATE, ELEC_CONSUMPTION, WATER_CONSUMPTION);
    }

    @Override
    public void applyTickEffect(CityState state) {
        // Roads have no per-tick effect on city state.
    }
}
