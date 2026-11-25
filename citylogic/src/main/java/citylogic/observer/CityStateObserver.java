package citylogic.observer;

import citylogic.domain.CityState;

/**
 * Observer Pattern: interface for objects that need to be notified
 * when the CityState changes (after each tick, placement, or demolition).
 */
public interface CityStateObserver {

    void onCityStateUpdated(CityState state);
}
