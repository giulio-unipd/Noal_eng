package citylogic.engine;

/**
 * Exception thrown when a building placement is rejected
 * (occupied cell, insufficient budget, not connected to road network).
 */
public class PlacementException extends RuntimeException {

    public PlacementException(String message) {
        super(message);
    }
}
