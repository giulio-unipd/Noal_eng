package citylogic.observer;

import citylogic.domain.CityState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for StatusLogger (US-09):
 * Observer registration, delta recording, event logging, history retrieval.
 */
class StatusLoggerTest {

    private CityState state;
    private StatusLogger logger;

    @BeforeEach
    void setUp() {
        state = new CityState(10000.0);
        logger = new StatusLogger();
        state.registerObserver(logger);
    }

    @Test
    void firstNotificationInitializesBaseline() {
        state.notifyObservers();
        // No history yet (baseline tick, no deltas computed)
        assertTrue(logger.getRecordedTicks().isEmpty());
    }

    @Test
    void secondNotificationRecordsDeltas() {
        state.notifyObservers(); // baseline
        state.updateBudget(-500);
        state.incrementTick();
        state.notifyObservers(); // tick 1 with deltas

        assertEquals(1, logger.getRecordedTicks().size());
        List<String> log = logger.getLogForTick(1);
        assertFalse(log.isEmpty());
        assertTrue(log.get(0).contains("Tick 1 deltas"));
        assertTrue(log.get(0).contains("Budget: -500"));
    }

    @Test
    void externalEventsAppearInTickLog() {
        state.notifyObservers(); // baseline
        logger.addEvent("Policy activated: Test Policy");
        state.incrementTick();
        state.notifyObservers(); // tick 1

        List<String> log = logger.getLogForTick(1);
        assertTrue(log.size() >= 2);
        // First entry is delta summary, second is the external event
        assertTrue(log.stream().anyMatch(e -> e.contains("Test Policy")));
    }

    @Test
    void multipleTicksRecordedInOrder() {
        state.notifyObservers(); // baseline

        for (int i = 0; i < 3; i++) {
            state.incrementTick();
            state.notifyObservers();
        }

        List<Integer> ticks = logger.getRecordedTicks();
        assertEquals(3, ticks.size());
        assertEquals(1, ticks.get(0));
        assertEquals(2, ticks.get(1));
        assertEquals(3, ticks.get(2));
    }

    @Test
    void getLatestLogReturnsLastTick() {
        state.notifyObservers(); // baseline
        state.incrementTick();
        state.notifyObservers(); // tick 1
        state.updateBudget(1000);
        state.incrementTick();
        state.notifyObservers(); // tick 2

        List<String> latest = logger.getLatestLog();
        assertFalse(latest.isEmpty());
        assertTrue(latest.get(0).contains("Tick 2"));
    }

    @Test
    void getLatestLogEmptyWhenNoHistory() {
        assertTrue(logger.getLatestLog().isEmpty());
    }

    @Test
    void historyIsUnmodifiable() {
        state.notifyObservers(); // baseline
        state.incrementTick();
        state.notifyObservers();

        assertThrows(UnsupportedOperationException.class,
                () -> logger.getHistory().put(99, List.of("hack")));
    }

    @Test
    void getLogForNonexistentTickReturnsEmptyList() {
        assertTrue(logger.getLogForTick(999).isEmpty());
    }

    @Test
    void deltasReflectPopulationChange() {
        state.notifyObservers(); // baseline
        state.updatePopulation(50);
        state.incrementTick();
        state.notifyObservers();

        List<String> log = logger.getLogForTick(1);
        assertTrue(log.get(0).contains("Population: +50"));
    }

    @Test
    void deltasReflectPollutionChange() {
        state.notifyObservers(); // baseline
        state.updatePollution(15.5);
        state.incrementTick();
        state.notifyObservers();

        List<String> log = logger.getLogForTick(1);
        assertTrue(log.get(0).contains("Pollution: +15"));
    }

    @Test
    void deltasReflectIndicesChange() {
        state.notifyObservers(); // baseline
        state.updateIndices(5.0, -3.0, 2.0);
        state.incrementTick();
        state.notifyObservers();

        List<String> log = logger.getLogForTick(1);
        String delta = log.get(0);
        assertTrue(delta.contains("Jobs: +5"));
        assertTrue(delta.contains("Health: -3"));
        assertTrue(delta.contains("Safety: +2"));
    }
}
