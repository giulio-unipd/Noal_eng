package citylogic.policy;

import citylogic.domain.CityState;

/**
 * Strategy: Environmental Tax policy.
 * Boosts Health and Safety indices per tick and reduces Pollution,
 * but penalises Budget through taxation.
 * Trade-off: citizen well-being at the cost of economic growth.
 */
public class EnvironmentalTaxPolicy implements CityPolicy {

    private static final String NAME = "Environmental Tax";

    /** Additive bonus to the Health index per tick */
    private static final double HEALTH_BOOST = 1.5;
    /** Additive bonus to the Safety index per tick */
    private static final double SAFETY_BOOST = 1.5;
    /** Budget penalty per tick (tax cost) */
    private static final double BUDGET_PENALTY = 80.0;

    /**
     * MECHANIC 3 — Policy Modifier:
     *   La pollution totale viene ridotta del 15% moltiplicando per 0.85,
     *   invece di sottrarre una costante fissa.
     *   Se CityState non espone setPollution(), usa l'equivalente:
     *     state.updatePollution(state.getPollution() * -0.15)
     */
    @Override
    public void applyPolicy(CityState state) {
        state.updateIndices(0, HEALTH_BOOST, SAFETY_BOOST);
        state.setPollution(state.getPollution() * 0.85);
        state.updateBudget(-BUDGET_PENALTY);
    }

    @Override
    public String getName() {
        return NAME;
    }
}
