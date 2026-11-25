package citylogic.persistence;

import citylogic.model.BuildingType;

/**
 * DTO representing a single occupied grid cell for JSON persistence.
 * Only occupied cells are serialized; empty cells are omitted.
 */
public class GridCellDto {

    private int row;
    private int col;
    private BuildingType buildingType;

    /** Default constructor required by Jackson. */
    public GridCellDto() { }

    public GridCellDto(int row, int col, BuildingType buildingType) {
        this.row = row;
        this.col = col;
        this.buildingType = buildingType;
    }

    public int getRow() { return row; }
    public void setRow(int row) { this.row = row; }

    public int getCol() { return col; }
    public void setCol(int col) { this.col = col; }

    public BuildingType getBuildingType() { return buildingType; }
    public void setBuildingType(BuildingType buildingType) { this.buildingType = buildingType; }
}
