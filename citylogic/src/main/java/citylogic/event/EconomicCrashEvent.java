package citylogic.event;

import citylogic.domain.CityGrid;
import citylogic.domain.CityState;

import java.util.ArrayList;
import java.util.List;

/**
 * Random event: Economic Crash (US-14).
 * Reduces the city budget by a configurable percentage and lowers
 * the Jobs satisfaction index.
 */
public class EconomicCrashEvent implements RandomEvent {

    private static final String NAME = "Economic Crash";
    private static final double DEFAULT_PROBABILITY = 0.03;
    private static final double BUDGET_LOSS_RATE = 0.20;
    private static final double JOBS_PENALTY = -8.0;
    private static final double SAFETY_PENALTY = -2.0;
    private static final double HEALTH_PENALTY = -1.0;

    private final double probability;

    public EconomicCrashEvent() {
        this(DEFAULT_PROBABILITY);
    }

    public EconomicCrashEvent(double probability) {
        this.probability = probability;
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public double getProbability() {
        return probability;
    }

    @Override
    public List<String> apply(CityState state, CityGrid grid) {
        List<String> log = new ArrayList<>();

        double budgetLoss = state.getBudget() * BUDGET_LOSS_RATE;
        state.updateBudget(-budgetLoss);
        state.updateIndices(JOBS_PENALTY, HEALTH_PENALTY, SAFETY_PENALTY);

        log.add("Event [Economic Crash]: budget reduced by " + String.format("%.1f", budgetLoss)
                + ", Jobs " + JOBS_PENALTY + ", Safety " + SAFETY_PENALTY
                + ", Health " + HEALTH_PENALTY);
        return log;
    }
}
