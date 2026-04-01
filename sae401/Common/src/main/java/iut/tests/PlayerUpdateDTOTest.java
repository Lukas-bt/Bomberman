package iut.tests;

import iut.DTO.PlayerUpdateDTO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerUpdateDTOTest {

    @Test
    void constructor_shouldStoreFields() {
        PlayerUpdateDTO dto = new PlayerUpdateDTO("player-1", 10, 20);

        assertEquals("player-1", dto.getId());
        assertEquals(10, dto.getX());
        assertEquals(20, dto.getY());
    }
}