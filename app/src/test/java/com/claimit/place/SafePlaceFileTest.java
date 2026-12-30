package com.claimit.place;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class SafePlaceFileTest {

    @Test
    void readsGoodRowsAndSkipsTheRest() {
        List<SafePlaceFile.Row> rows = SafePlaceFile.read(List.of(
                "amenity\tname\t@lat\t@lon",
                "police\tTown Police\t13.34\t74.74",
                "fuel\t\t13.35\t74.75",
                "bank\tSome Bank\t13.35\t74.75",
                "police\tNo position\t\t"));
        assertEquals(2, rows.size());
        assertEquals("Town Police", rows.get(0).name());
        assertEquals("Petrol pump", rows.get(1).name());
    }
}
