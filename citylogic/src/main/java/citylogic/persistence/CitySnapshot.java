package citylogic.persistence;

import java.util.List;

/**
 * Data Transfer Object for serializing/deserializing the full City State
 * to/from JSON using Jackson Databind (US-10, US-11).
 * Decouples the persistence format from domain classes (Clean Architecture).
 */
public class CitySnapshot {

    private int gridWidth;
    private int gridHeight;
    private double budget;
    private int population;
    private double pollution;
    private double jobs;
    private double health;
    private double safety;
    private int currentTick;
    private String activePolicyName;
    private List<GridCellDto> cells;

    /** Default constructor required by Jackson. */
    public CitySnapshot() { }

    // --- Getters and Setters ---

    public int getGridWidth() { return gridWidth; }
    public void setGridWidth(int gridWidth) { this.gridWidth = gridWidth; }

    public int getGridHeight() { return gridHeight; }
    public void setGridHeight(int gridHeight) { this.gridHeight = gridHeight; }

    public double getBudget() { return budget; }
    public void setBudget(double budget) { this.budget = budget; }

    public int getPopulation() { return population; }
    public void setPopulation(int population) { this.population = population; }

    public double getPollution() { return pollution; }
    public void setPollution(double pollution) { this.pollution = pollution; }

    public double getJobs() { return jobs; }
    public void setJobs(double jobs) { this.jobs = jobs; }

    public double getHealth() { return health; }
    public void setHealth(double health) { this.health = health; }

    public double getSafety() { return safety; }
    public void setSafety(double safety) { this.safety = safety; }

    public int getCurrentTick() { return currentTick; }
    public void setCurrentTick(int currentTick) { this.currentTick = currentTick; }

    public String getActivePolicyName() { return activePolicyName; }
    public void setActivePolicyName(String activePolicyName) { this.activePolicyName = activePolicyName; }

    public List<GridCellDto> getCells() { return cells; }
    public void setCells(List<GridCellDto> cells) { this.cells = cells; }
}
