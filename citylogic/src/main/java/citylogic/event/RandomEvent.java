package citylogic.event;

import citylogic.domain.CityGrid;
import citylogic.domain.CityState;

import java.util.List;

/**
 * Base interface for dynamic random events (US-14).
 * Each event defines its name, effect on the simulation, and the log
 * entries it produces. Events are dispatched via the Observer Pattern —
 * the engine does not know the concrete event classes it triggers.
 */
public interface RandomEvent {

    /** Display name of the event (e.g. "Heatwave"). */
    String getName();

    /** Probability of this event firing on any given tick (0.0–1.0). */
    double getProbability();

    /**
     * Applies the event's effect to the city state and grid.
     * Returns a list of event-log entries describing what happened.
     */
    List<String> apply(CityState state, CityGrid grid);
}
