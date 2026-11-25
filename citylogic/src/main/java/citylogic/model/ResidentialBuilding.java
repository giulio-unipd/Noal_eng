package citylogic.model;

import citylogic.domain.CityState;

/**
 * A residential building that houses citizens.
 * Consumes electricity and water; population growth is handled by the engine's
 * growth-rule evaluation (requires nearby power plant and sufficient resources).
 */
public class ResidentialBuilding extends Building {

    private static final double COST = 500.0;
    private static final double REFUND_RATE = 0.5;
    private static final double ELEC_CONSUMPTION = 2.0;
    private static final double WATER_CONSUMPTION = 1.5;

    private static final double SAFETY_DELTA = 0.5;

    private int residents;

    public ResidentialBuilding() {
        super(BuildingType.RESIDENTIAL, COST, REFUND_RATE, ELEC_CONSUMPTION, WATER_CONSUMPTION);
        this.residents = 0;
    }

    @Override
    public void applyTickEffect(CityState state) {
        state.addElectricityDemand(electricityConsumption);
        state.addWaterDemand(waterConsumption);
        // Inhabited areas contribute to neighbourhood safety
        state.updateIndices(0, 0, SAFETY_DELTA);
    }

    public int getResidents() {
        return residents;
    }

    public void setResidents(int residents) {
        this.residents = residents;
    }
}
