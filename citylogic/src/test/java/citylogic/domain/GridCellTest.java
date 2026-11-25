package citylogic.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for GridCell.
 */
class GridCellTest {

    private GridCell cell;

    @BeforeEach
    void setUp() {
        cell = new GridCell(3, 7);
    }

    @Test
    void cellHasCorrectCoordinates() {
        assertEquals(3, cell.getRow());
        assertEquals(7, cell.getCol());
    }

    @Test
    void cellIsInitiallyEmpty() {
        assertTrue(cell.isEmpty());
        assertNull(cell.getOccupant());
    }

    @Test
    void setAndClearOccupant() {
        citylogic.model.Road road = new citylogic.model.Road();
        cell.setOccupant(road);

        assertFalse(cell.isEmpty());
        assertEquals(road, cell.getOccupant());

        cell.clearOccupant();
        assertTrue(cell.isEmpty());
        assertNull(cell.getOccupant());
    }
}
