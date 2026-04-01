package iut.tests;

import iut.DTO.BombDTO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BombDTOTest {

    @Test
    void constructor_shouldStoreFields() {
        BombDTO dto = new BombDTO("bomb-1", 4, 9, 3);

        assertEquals("bomb-1", dto.getId());
        assertEquals(4, dto.getX());
        assertEquals(9, dto.getY());
        assertEquals(3, dto.getTimer());
    }
}