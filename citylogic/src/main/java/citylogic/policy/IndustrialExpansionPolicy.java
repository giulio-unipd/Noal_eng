package citylogic.policy;

import citylogic.domain.CityState;

/**
 * Strategy: Industrial Expansion policy.
 * Boosts the Jobs index and Budget per tick, but increases Pollution.
 * Trade-off: economic growth at the cost of environmental quality.
 */
public class IndustrialExpansionPolicy implements CityPolicy {

    private static final String NAME = "Industrial Expansion";

    /** Additive bonus to the Jobs index per tick */
    private static final double JOBS_BOOST = 2.0;
    /** Extra budget income per tick */
    private static final double BUDGET_BONUS = 100.0;

    /**
     * MECHANIC 3 — Policy Modifier:
     *   La pollution totale viene aumentata del 15% moltiplicando per 1.15,
     *   invece di aggiungere una costante fissa.
     *   Se CityState non espone setPollution(), usa l'equivalente:
     *     state.updatePollution(state.getPollution() * 0.15)
     */
    @Override
    public void applyPolicy(CityState state) {
        state.updateIndices(JOBS_BOOST, 0, 0);
        state.updateBudget(BUDGET_BONUS);
        state.setPollution(state.getPollution() * 1.15);
    }

    @Override
    public String getName() {
        return NAME;
    }
}
