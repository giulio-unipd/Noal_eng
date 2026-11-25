package citylogic.event;

import citylogic.domain.CityGrid;
import citylogic.domain.CityState;
import citylogic.domain.GridCell;

import java.util.ArrayList;
import java.util.List;

/**
 * Random event: Heatwave (US-14).
 * Doubles electricity consumption for all buildings for the current tick,
 * interacting with US-13 resource tracking. Also decreases Health index.
 */
public class HeatwaveEvent implements RandomEvent {

    private static final String NAME = "Heatwave";
    private static final double DEFAULT_PROBABILITY = 0.04;
    private static final double HEALTH_PENALTY = -5.0;
    private static final double SAFETY_PENALTY = -1.5;
    private static final double JOBS_PENALTY = -1.0;

    private final double probability;

    public HeatwaveEvent() {
        this(DEFAULT_PROBABILITY);
    }

    public HeatwaveEvent(double probability) {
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

        // Double the current electricity demand (simulating doubled consumption)
        double extraDemand = state.getElectricityDemand();
        state.addElectricityDemand(extraDemand);

        // Reduce health due to heat stress; minor safety and jobs impact
        state.updateIndices(JOBS_PENALTY, HEALTH_PENALTY, SAFETY_PENALTY);

        log.add("Event [Heatwave]: electricity demand doubled (+"
                + String.format("%.1f", extraDemand) + "), Health " + HEALTH_PENALTY
                + ", Safety " + SAFETY_PENALTY + ", Jobs " + JOBS_PENALTY);
        return log;
    }
}
