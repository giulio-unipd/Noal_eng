package citylogic.model;

import citylogic.domain.CityState;

/**
 * An industrial building (factory).
 * Increases Budget and Pollution per tick; contributes positively to Jobs
 * but negatively to Health when near residential buildings (handled by engine).
 */
public class IndustrialBuilding extends Building {

    private static final double COST = 800.0;
    private static final double REFUND_RATE = 0.4;
    private static final double ELEC_CONSUMPTION = 5.0;
    private static final double WATER_CONSUMPTION = 3.0;

    private static final double INCOME_PER_TICK = 150.0;
    private static final double POLLUTION_PER_TICK = 10.0;
    private static final double JOBS_DELTA = 3.0;
    private static final double HEALTH_DELTA = -1.0;
    private static final double SAFETY_DELTA = -0.3;

    private final double productionRate;

    public IndustrialBuilding() {
        super(BuildingType.INDUSTRIAL, COST, REFUND_RATE, ELEC_CONSUMPTION, WATER_CONSUMPTION);
        this.productionRate = INCOME_PER_TICK;
    }

    @Override
    public void applyTickEffect(CityState state) {
        // Fallback: chiamato solo se l'engine non usa applyTickEffectWithParkModifier
        applyTickEffectWithParkModifier(state, false);
    }

    /**
     * Variante di applyTickEffect che dimezza l'inquinamento se un parco è vicino.
     * Chiamato da SimulationEngine invece di applyTickEffect per le industrie.
     *
     * MECHANIC 2 — Park Buff:
     *   se parkNearby == true, la pollution prodotta questo tick è ridotta del 50%.
     */
    public void applyTickEffectWithParkModifier(CityState state, boolean parkNearby) {
        state.updateBudget(INCOME_PER_TICK);
        double pollution = parkNearby ? POLLUTION_PER_TICK * 0.5 : POLLUTION_PER_TICK;
        state.updatePollution(pollution);
        state.addElectricityDemand(electricityConsumption);
        state.addWaterDemand(waterConsumption);
        state.updateIndices(JOBS_DELTA, HEALTH_DELTA, SAFETY_DELTA);
    }

    /**
     * MECHANIC 1 — Demolizione Industrie:
     *   Il delta dei Jobs NON viene applicato qui con un valore fisso.
     *   Il calcolo dinamico (totalJobs / industrialCount) è responsabilità di
     *   SimulationEngine.demolishBuilding(), che lo applica prima di chiamare
     *   questo metodo. Qui si correggono solo pollution, health e safety.
     */
    @Override
    public void applyRemovalEffect(CityState state) {
        state.updatePollution(-POLLUTION_PER_TICK);
        // HEALTH_DELTA è negativo (-1.0), quindi -HEALTH_DELTA ripristina il malus
        // SAFETY_DELTA è negativo (-0.3), stessa logica
        state.updateIndices(0, -HEALTH_DELTA, -SAFETY_DELTA);
    }

    public double getProductionRate() {
        return productionRate;
    }
}
