package com.mariacare;

import com.mariacare.model.AvailabilityWindow;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AvailabilityWindowTest {

    @Test
    void parsesWeekdayHours() {
        AvailabilityWindow window = AvailabilityWindow.parse("Mon-Fri 08:00-16:00");
        assertEquals("Mon-Fri", window.days());
        assertEquals(8 * 60, window.startMinutes());
        assertEquals(16 * 60, window.endMinutes());
    }

    @Test
    void overlapsRequestedHours() {
        AvailabilityWindow window = AvailabilityWindow.parse("Tue-Sat 08:30-16:30");
        assertTrue(window.overlaps(AvailabilityWindow.parseClock("09:00"), AvailabilityWindow.parseClock("12:00")));
        assertFalse(window.overlaps(AvailabilityWindow.parseClock("17:00"), AvailabilityWindow.parseClock("19:00")));
    }
}
