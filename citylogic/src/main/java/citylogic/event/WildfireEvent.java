package citylogic.event;

import citylogic.domain.CityGrid;
import citylogic.domain.CityState;
import citylogic.domain.GridCell;
import citylogic.model.BuildingType;

import java.util.ArrayList;
import java.util.List;

/**
 * Random event: Wildfire.
 * A conditional event that can only trigger on the tick immediately after
 * a Fire event. Destroys 1-3 additional buildings (same last-of-kind
 * protection rules) and broadly impacts city metrics.
 */
public class WildfireEvent implements RandomEvent {

    private static final String NAME = "Wildfire";
    private static final double DEFAULT_PROBABILITY = 0.25;
    private static final double EMERGENCY_COST_PER_BUILDING = 400.0;
    private static final double SAFETY_PENALTY = -5.0;
    private static final double HEALTH_PENALTY = -6.0;
    private static final double JOBS_PENALTY = -3.0;
    private static final double POLLUTION_INCREASE = 8.0;
    private static final int MAX_BUILDINGS_DESTROYED = 3;
    private static final int CASUALTIES_PER_BUILDING = 1;

    private final double probability;

    public WildfireEvent() {
        this(DEFAULT_PROBABILITY);
    }

    public WildfireEvent(double probability) {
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
        int destroyed = 0;

        for (int i = 0; i < MAX_BUILDINGS_DESTROYED; i++) {
            List<GridCell> candidates = AttackEvent.getBurnableCandidates(grid, state);
            if (candidates.isEmpty()) break;

            GridCell target = candidates.get((int) (Math.random() * candidates.size()));
            BuildingType type = target.getOccupant().getType();
            int row = target.getRow();
            int col = target.getCol();
            target.getOccupant().applyRemovalEffect(state);
            target.clearOccupant();
            destroyed++;

            log.add("Event [Wildfire]: destroyed " + type + " at (" + row + "," + col + ")");
        }

        double totalCost = destroyed * EMERGENCY_COST_PER_BUILDING;
        int casualties = destroyed * CASUALTIES_PER_BUILDING;
        state.updateBudget(-totalCost);
        state.updatePopulation(-casualties);
        state.updatePollution(POLLUTION_INCREASE);
        state.updateIndices(JOBS_PENALTY, HEALTH_PENALTY, SAFETY_PENALTY);

        if (destroyed == 0) {
            log.add("Event [Wildfire]: fire spread blocked \u2014 no vulnerable buildings");
        }
        log.add("Event [Wildfire]: " + destroyed + " buildings destroyed, emergency cost "
                + String.format("%.0f", totalCost) + ", casualties " + casualties
                + ", pollution +" + POLLUTION_INCREASE
                + ", Safety " + SAFETY_PENALTY + ", Health " + HEALTH_PENALTY
                + ", Jobs " + JOBS_PENALTY);
        return log;
    }
}
