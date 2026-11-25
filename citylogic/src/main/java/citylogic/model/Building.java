package citylogic.model;

import citylogic.domain.CityState;

/**
 * Abstract base class for all entities that can occupy a grid cell.
 * Each concrete subclass defines its per-tick effect on the CityState.
 */
public abstract class Building {

    protected final BuildingType type;
    protected final double constructionCost;
    protected final double demolitionRefundRate;
    protected final double electricityConsumption;
    protected final double waterConsumption;

    protected Building(BuildingType type, double constructionCost, double demolitionRefundRate,
                       double electricityConsumption, double waterConsumption) {
        this.type = type;
        this.constructionCost = constructionCost;
        this.demolitionRefundRate = demolitionRefundRate;
        this.electricityConsumption = electricityConsumption;
        this.waterConsumption = waterConsumption;
    }

    /**
     * Applies this building's per-tick effects to the CityState
     * (budget, pollution, resource demand/supply, satisfaction indices).
     */
    public abstract void applyTickEffect(CityState state);

    public double getConstructionCost() {
        return constructionCost;
    }

    public double getDemolitionRefund() {
        return constructionCost * demolitionRefundRate;
    }

    public BuildingType getType() {
        return type;
    }

    public double getElectricityConsumption() {
        return electricityConsumption;
    }

    public double getWaterConsumption() {
        return waterConsumption;
    }

    /**
     * Applies immediate corrections to CityState when this building is demolished.
     * Default implementation does nothing; subclasses override as needed.
     */
    public void applyRemovalEffect(CityState state) {
        // no-op by default
    }
}
