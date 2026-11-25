package citylogic.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for CityGrid: creation, cell access, neighbours, road connectivity.
 */
class CityGridTest {

    private CityGrid grid;

    @BeforeEach
    void setUp() {
        grid = new CityGrid(20, 20);
    }

    @Test
    void gridHasCorrectDimensions() {
        assertEquals(20, grid.getWidth());
        assertEquals(20, grid.getHeight());
    }

    @Test
    void allCellsAreInitiallyEmpty() {
        for (int r = 0; r < 20; r++) {
            for (int c = 0; c < 20; c++) {
                assertTrue(grid.getCell(r, c).isEmpty());
            }
        }
    }

    @Test
    void getCellOutOfBoundsThrowsException() {
        assertThrows(IndexOutOfBoundsException.class, () -> grid.getCell(-1, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> grid.getCell(0, 20));
        assertThrows(IndexOutOfBoundsException.class, () -> grid.getCell(20, 0));
    }

    @Test
    void getOccupiedCellsReturnsEmptyListInitially() {
        assertTrue(grid.getOccupiedCells().isEmpty());
    }

    @Test
    void getNeighboursReturnsCorrectCountInCenter() {
        // Cell (10,10) with radius 1: should have 4 neighbours (Manhattan distance)
        var neighbours = grid.getNeighbours(10, 10, 1);
        assertEquals(4, neighbours.size());
    }

    @Test
    void getNeighboursAtCornerIsLimited() {
        // Cell (0,0) with radius 1: should have 2 neighbours
        var neighbours = grid.getNeighbours(0, 0, 1);
        assertEquals(2, neighbours.size());
    }

    @Test
    void isConnectedToRoadNetworkReturnsFalseForEmptyGrid() {
        assertFalse(grid.isConnectedToRoadNetwork(5, 5));
    }
}
