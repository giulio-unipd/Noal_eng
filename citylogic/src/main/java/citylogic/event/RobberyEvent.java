package citylogic.event;

import citylogic.domain.CityGrid;
import citylogic.domain.CityState;

import java.util.ArrayList;
import java.util.List;

/**
 * Random event: Robbery.
 * Reduces budget, Safety, and Health indices. Its effective probability
 * scales inversely with the current Safety index — a less safe city
 * attracts more crime.
 */
public class RobberyEvent implements RandomEvent {

    private static final String NAME = "Robbery";
    private static final double DEFAULT_BASE_PROBABILITY = 0.02;
    private static final double BUDGET_LOSS = 300.0;
    private static final double SAFETY_PENALTY = -4.0;
    private static final double HEALTH_PENALTY = -1.5;
    private static final double JOBS_PENALTY = -1.0;
    private static final int CASUALTIES = 1;

    private final double baseProbability;

    public RobberyEvent() {
        this(DEFAULT_BASE_PROBABILITY);
    }

    public RobberyEvent(double baseProbability) {
        this.baseProbability = baseProbability;
    }

    @Override
    public String getName() {
        return NAME;
    }

    /**
     * Effective probability scales with insecurity: base × (100 − safety) / 100.
     * At safety = 100 the probability is 0; at safety = 0 it equals the base.
     */
    @Override
    public double getProbability() {
        return baseProbability;
    }

    /**
     * Returns the effective probability given the current safety level.
     */
    public double getEffectiveProbability(double currentSafety) {
        return baseProbability * (100.0 - Math.max(0, Math.min(100, currentSafety))) / 100.0;
    }

    @Override
    public List<String> apply(CityState state, CityGrid grid) {
        List<String> log = new ArrayList<>();

        state.updateBudget(-BUDGET_LOSS);
        state.updatePopulation(-CASUALTIES);
        state.updateIndices(JOBS_PENALTY, HEALTH_PENALTY, SAFETY_PENALTY);

        log.add("Event [Robbery]: budget -" + String.format("%.0f", BUDGET_LOSS)
                + ", casualties " + CASUALTIES
                + ", Safety " + SAFETY_PENALTY + ", Health " + HEALTH_PENALTY
                + ", Jobs " + JOBS_PENALTY);
        return log;
    }
}
