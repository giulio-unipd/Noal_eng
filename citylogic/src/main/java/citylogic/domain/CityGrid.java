package citylogic.domain;

import citylogic.model.Building;
import citylogic.model.BuildingType;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 * Represents the city's 2D grid of cells.
 * Supports spatial queries (neighbours, road connectivity).
 */
public class CityGrid {

    private final int width;
    private final int height;
    private final GridCell[][] cells;

    public CityGrid(int width, int height) {
        this.width = width;
        this.height = height;
        this.cells = new GridCell[height][width];
        for (int r = 0; r < height; r++) {
            for (int c = 0; c < width; c++) {
                cells[r][c] = new GridCell(r, c);
            }
        }
    }

    public GridCell getCell(int row, int col) {
        if (row < 0 || row >= height || col < 0 || col >= width) {
            throw new IndexOutOfBoundsException(
                    "Cell (" + row + ", " + col + ") is out of grid bounds [0.." + (height - 1) + "][0.." + (width - 1) + "]");
        }
        return cells[row][col];
    }

    /**
     * Returns all cells that currently contain a building.
     */
    public List<GridCell> getOccupiedCells() {
        List<GridCell> occupied = new ArrayList<>();
        for (int r = 0; r < height; r++) {
            for (int c = 0; c < width; c++) {
                if (!cells[r][c].isEmpty()) {
                    occupied.add(cells[r][c]);
                }
            }
        }
        return occupied;
    }

    /**
     * Returns all cells within the given Manhattan-distance radius of (row, col).
     */
    public List<GridCell> getNeighbours(int row, int col, int radius) {
        List<GridCell> neighbours = new ArrayList<>();
        for (int r = Math.max(0, row - radius); r <= Math.min(height - 1, row + radius); r++) {
            for (int c = Math.max(0, col - radius); c <= Math.min(width - 1, col + radius); c++) {
                if (r == row && c == col) {
                    continue;
                }
                int distance = Math.abs(r - row) + Math.abs(c - col);
                if (distance <= radius) {
                    neighbours.add(cells[r][c]);
                }
            }
        }
        return neighbours;
    }

    /**
     * Checks whether the cell at (row, col) is adjacent (4-directional) to a road,
     * or can reach the road network via BFS through adjacent roads.
     * A cell is considered "connected to the road network" if at least one
     * of its 4-directional neighbours contains a Road.
     */
    public boolean isConnectedToRoadNetwork(int row, int col) {
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int[] d : directions) {
            int nr = row + d[0];
            int nc = col + d[1];
            if (nr >= 0 && nr < height && nc >= 0 && nc < width) {
                Building neighbour = cells[nr][nc].getOccupant();
                if (neighbour != null && neighbour.getType() == BuildingType.ROAD) {
                    return true;
                }
            }
        }
        return false;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }
}
