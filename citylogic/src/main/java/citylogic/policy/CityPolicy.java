package citylogic.policy;

import citylogic.domain.CityState;

/**
 * Strategy Pattern: interface for interchangeable city policies.
 * Each policy defines how building effects are weighted against
 * Satisfaction Indices and how Budget and Pollution scale per tick.
 */
public interface CityPolicy {

    /**
     * Applies this policy's modifiers to the CityState after building
     * effects have been computed for the current tick.
     */
    void applyPolicy(CityState state);

    /**
     * Returns the display name of this policy.
     */
    String getName();
}
