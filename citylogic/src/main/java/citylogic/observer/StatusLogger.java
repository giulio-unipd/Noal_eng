package citylogic.observer;

import citylogic.domain.CityState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Observer Pattern (GoF): records per-tick metric deltas and events (US-09).
 * Observes the CityState — fully decoupled from the engine.
 * <p>
 * After each tick the logger records delta values for Budget, Population,
 * Pollution, Happiness, and all three Satisfaction Indices.
 * External event messages (rule violations, policy changes, random events)
 * are appended via {@link #addEvent(String)}.
 */
public class StatusLogger implements CityStateObserver {

    /** Snapshot of metric values from the previous notification. */
    private double prevBudget;
    private int prevPopulation;
    private double prevPollution;
    private double prevJobs;
    private double prevHealth;
    private double prevSafety;
    private double prevHappiness;
    private boolean initialized;

    /** Current-tick event entries (deltas + external messages). */
    private final List<String> currentTickLog;

    /** Historical log indexed by tick number. */
    private final Map<Integer, List<String>> history;

    public StatusLogger() {
        this.currentTickLog = new ArrayList<>();
        this.history = new LinkedHashMap<>();
        this.initialized = false;
    }

    /**
     * Adds an external event message to the current tick's log.
     * Called by the engine for policy changes, rule violations, random events.
     */
    public void addEvent(String message) {
        currentTickLog.add(message);
    }

    /**
     * Called by the CityState when it notifies observers.
     * Computes and records delta values for all metrics.
     */
    @Override
    public void onCityStateUpdated(CityState state) {
        if (!initialized) {
            // First notification: capture baseline, no deltas
            captureSnapshot(state);
            initialized = true;
            return;
        }

        // Compute deltas
        double dBudget = state.getBudget() - prevBudget;
        int dPopulation = state.getPopulation() - prevPopulation;
        double dPollution = state.getPollution() - prevPollution;
        double dJobs = state.getIndices().getJobs() - prevJobs;
        double dHealth = state.getIndices().getHealth() - prevHealth;
        double dSafety = state.getIndices().getSafety() - prevSafety;
        double dHappiness = state.getHappiness() - prevHappiness;

        // Add delta summary at the beginning of the current tick log
        currentTickLog.add(0, String.format(
                "Tick %d deltas — Budget: %+.1f | Population: %+d | Pollution: %+.1f | "
                        + "Jobs: %+.1f | Health: %+.1f | Safety: %+.1f | Happiness: %+.2f",
                state.getCurrentTick(), dBudget, dPopulation, dPollution,
                dJobs, dHealth, dSafety, dHappiness));

        // Archive and reset for next tick
        history.put(state.getCurrentTick(), List.copyOf(currentTickLog));
        currentTickLog.clear();

        captureSnapshot(state);
    }

    private void captureSnapshot(CityState state) {
        prevBudget = state.getBudget();
        prevPopulation = state.getPopulation();
        prevPollution = state.getPollution();
        prevJobs = state.getIndices().getJobs();
        prevHealth = state.getIndices().getHealth();
        prevSafety = state.getIndices().getSafety();
        prevHappiness = state.getHappiness();
    }

    /** Returns the log entries for a specific tick (empty list if not available). */
    public List<String> getLogForTick(int tick) {
        return history.getOrDefault(tick, List.of());
    }

    /** Returns all recorded tick numbers in chronological order. */
    public List<Integer> getRecordedTicks() {
        return List.copyOf(history.keySet());
    }

    /** Clears all recorded history and resets the logger to its initial state. */
    public void clear() {
        history.clear();
        currentTickLog.clear();
        initialized = false;
    }

    /** Returns the full history map (tick → log entries). */
    public Map<Integer, List<String>> getHistory() {
        return Map.copyOf(history);
    }

    /** Returns the latest tick's log (most recent entry in history). */
    public List<String> getLatestLog() {
        if (history.isEmpty()) {
            return List.of();
        }
        int lastTick = -1;
        for (int t : history.keySet()) {
            lastTick = t;
        }
        return history.get(lastTick);
    }
}
