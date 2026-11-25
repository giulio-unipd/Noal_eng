package citylogic.domain;

import citylogic.observer.CityStateObserver;

import java.util.ArrayList;
import java.util.List;

/**
 * Central shared state of the simulation.
 * Holds direct global metrics, resource balances, tick counter,
 * and Satisfaction Indices. Notifies registered observers after state changes.
 */
public class CityState {

    private static final double DEFAULT_BUDGET = 10000.0;
    private static final double MAX_ABS_METRIC = 1_000_000_000.0;

    private double budget;
    private int population;
    private double pollution;
    private double electricitySupply;
    private double electricityDemand;
    private double waterSupply;
    private double waterDemand;
    private int currentTick;
    private final SatisfactionIndices indices;
    private final List<CityStateObserver> observers;

    public CityState(double initialBudget) {
        this.budget = initialBudget;
        this.population = 0;
        this.pollution = 0.0;
        this.electricitySupply = 0.0;
        this.electricityDemand = 0.0;
        this.waterSupply = 0.0;
        this.waterDemand = 0.0;
        this.currentTick = 0;
        this.indices = new SatisfactionIndices();
        this.observers = new ArrayList<>();
    }

    public CityState() {
        this(DEFAULT_BUDGET);
    }

    // --- Budget ---

    public void updateBudget(double delta) {
        this.budget = clampMetric(this.budget + delta);
    }

    public double getBudget() {
        return budget;
    }

    public void setBudget(double budget) {
        this.budget = clampMetric(budget);
    }

    // --- Population ---

    public void updatePopulation(int delta) {
        long next = (long) this.population + delta;
        if (next < 0L) {
            this.population = 0;
        } else if (next > Integer.MAX_VALUE) {
            this.population = Integer.MAX_VALUE;
        } else {
            this.population = (int) next;
        }
    }

    public int getPopulation() {
        return population;
    }

    public void setPopulation(int population) {
        this.population = Math.max(0, population);
    }

    // --- Pollution ---

    public void updatePollution(double delta) {
        this.pollution = Math.max(0.0, clampMetric(this.pollution + delta));
    }

    public double getPollution() {
        return pollution;
    }

    public void setPollution(double pollution) {
        this.pollution = Math.max(0.0, clampMetric(pollution));
    }

    // --- Electricity ---

    public void addElectricitySupply(double amount) {
        this.electricitySupply = clampMetric(this.electricitySupply + amount);
    }

    public void addElectricityDemand(double amount) {
        this.electricityDemand = clampMetric(this.electricityDemand + amount);
    }

    public double getElectricityBalance() {
        return electricitySupply - electricityDemand;
    }

    public double getElectricitySupply() {
        return electricitySupply;
    }

    public double getElectricityDemand() {
        return electricityDemand;
    }

    // --- Water ---

    public void addWaterSupply(double amount) {
        this.waterSupply = clampMetric(this.waterSupply + amount);
    }

    public void addWaterDemand(double amount) {
        this.waterDemand = clampMetric(this.waterDemand + amount);
    }

    public double getWaterBalance() {
        return waterSupply - waterDemand;
    }

    public double getWaterSupply() {
        return waterSupply;
    }

    public double getWaterDemand() {
        return waterDemand;
    }

    // --- Satisfaction Indices ---

    public void updateIndices(double dJobs, double dHealth, double dSafety) {
        indices.update(dJobs, dHealth, dSafety);
    }

    public SatisfactionIndices getIndices() {
        return indices;
    }

    /**
     * Happiness is derived from Health and Safety via the SatisfactionIndices.
     */
    public double getHappiness() {
        return indices.getHappiness();
    }

    /**
     * Population growth rate derived from Jobs index.
     */
    public double getPopulationGrowthRate() {
        return indices.getPopulationGrowthRate();
    }

    // --- Tick ---

    public int getCurrentTick() {
        return currentTick;
    }

    /**
     * Sets the tick counter directly (used for restoring persisted state).
     */
    public void setCurrentTick(int tick) {
        this.currentTick = Math.max(0, tick);
    }

    public void incrementTick() {
        if (this.currentTick < Integer.MAX_VALUE) {
            this.currentTick++;
        }
    }

    /**
     * Resets per-tick accumulators (electricity/water supply and demand)
     * before a new tick computation begins.
     */
    public void resetTickAccumulators() {
        this.electricitySupply = 0.0;
        this.electricityDemand = 0.0;
        this.waterSupply = 0.0;
        this.waterDemand = 0.0;
    }

    private double clampMetric(double value) {
        if (Double.isNaN(value)) {
            return 0.0;
        }
        if (Double.isInfinite(value)) {
            return value > 0 ? MAX_ABS_METRIC : -MAX_ABS_METRIC;
        }
        return Math.max(-MAX_ABS_METRIC, Math.min(MAX_ABS_METRIC, value));
    }

    // --- Observer Pattern ---

    public void registerObserver(CityStateObserver observer) {
        observers.add(observer);
    }

    public void removeObserver(CityStateObserver observer) {
        observers.remove(observer);
    }

    public List<CityStateObserver> getObservers() {
        return List.copyOf(observers);
    }

    public void notifyObservers() {
        for (CityStateObserver observer : observers) {
            observer.onCityStateUpdated(this);
        }
    }
}
