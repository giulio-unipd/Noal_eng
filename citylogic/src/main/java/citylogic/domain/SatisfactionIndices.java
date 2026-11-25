package citylogic.domain;

/**
 * Tracks citizen satisfaction indices (Jobs, Health, Safety) and computes
 * derived metrics (Happiness, Population growth rate).
 * Values are clamped to the range [0, 100].
 */
public class SatisfactionIndices {

    private static final double MIN_VALUE = 0.0;
    private static final double MAX_VALUE = 100.0;

    private static final double DEFAULT_JOBS = 50.0;
    private static final double DEFAULT_HEALTH = 50.0;
    private static final double DEFAULT_SAFETY = 50.0;

    private double jobs;
    private double health;
    private double safety;

    public SatisfactionIndices() {
        this.jobs = DEFAULT_JOBS;
        this.health = DEFAULT_HEALTH;
        this.safety = DEFAULT_SAFETY;
    }

    /**
     * Applies additive deltas to each index, clamping results to [0, 100].
     */
    public void update(double dJobs, double dHealth, double dSafety) {
        this.jobs = clamp(this.jobs + dJobs);
        this.health = clamp(this.health + dHealth);
        this.safety = clamp(this.safety + dSafety);
    }

    /**
     * Multiplies each index by the given factor (used by policies).
     * Results are clamped to [0, 100].
     */
    public void scaleWeights(double jobsFactor, double healthFactor, double safetyFactor) {
        this.jobs = clamp(this.jobs * jobsFactor);
        this.health = clamp(this.health * healthFactor);
        this.safety = clamp(this.safety * safetyFactor);
    }

    /**
     * Happiness is derived as a weighted average of Health (60%) and Safety (40%).
     */
    public double getHappiness() {
        return 0.6 * health + 0.4 * safety;
    }

    /**
     * Population growth rate derived from the Jobs index.
     * Returns a percentage rate (e.g., 0.02 means 2% growth).
     */
    public double getPopulationGrowthRate() {
        return jobs / 5000.0;
    }

    public double getJobs() {
        return jobs;
    }

    public void setJobs(double jobs) {
        this.jobs = clamp(jobs);
    }

    public double getHealth() {
        return health;
    }

    public void setHealth(double health) {
        this.health = clamp(health);
    }

    public double getSafety() {
        return safety;
    }

    public void setSafety(double safety) {
        this.safety = clamp(safety);
    }

    public void reset() {
        this.jobs = DEFAULT_JOBS;
        this.health = DEFAULT_HEALTH;
        this.safety = DEFAULT_SAFETY;
    }

    private double clamp(double value) {
        return Math.max(MIN_VALUE, Math.min(MAX_VALUE, value));
    }
}
