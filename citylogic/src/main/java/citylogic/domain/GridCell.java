package citylogic.domain;

import citylogic.model.Building;

/**
 * Represents a single cell in the city grid.
 * A cell may optionally contain one Building occupant.
 */
public class GridCell {

    private final int row;
    private final int col;
    private Building occupant;

    public GridCell(int row, int col) {
        this.row = row;
        this.col = col;
        this.occupant = null;
    }

    public boolean isEmpty() {
        return occupant == null;
    }

    public Building getOccupant() {
        return occupant;
    }

    public void setOccupant(Building building) {
        this.occupant = building;
    }

    public void clearOccupant() {
        this.occupant = null;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }
}
