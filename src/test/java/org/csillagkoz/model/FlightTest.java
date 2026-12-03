package org.csillagkoz.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class FlightTest {

    private Flight flight;

    @BeforeEach
    void setUp() {
        Destination dest = new Destination("Ceres Bányaközpont", "PLANET", 140000, 0);
        flight = new Flight("CERES-01", dest,
                LocalDateTime.now().plusDays(5),
                LocalDateTime.now().plusDays(3), 2);
    }

    @Test
    @DisplayName("Helyfoglalás csökkenti a szabad helyeket és megteléskor frissíti a státuszt")
    void testBookSeatChangesStatusWhenFull() {
        assertEquals(2, flight.getAvailableSeats());
        assertEquals("FOGLALHATÓ", flight.getStatus());

        assertTrue(flight.bookSeat());
        assertEquals(1, flight.getAvailableSeats());
        assertEquals("FOGLALHATÓ", flight.getStatus());

        assertTrue(flight.bookSeat());
        assertEquals(0, flight.getAvailableSeats());
        assertEquals("MEGTELT", flight.getStatus());

        // Telt járatra már nem lehet foglalni
        assertFalse(flight.bookSeat());
        assertEquals(0, flight.getAvailableSeats());
    }

    @Test
    @DisplayName("setAvailableSeats nem enged negatív vagy maximum feletti értéket")
    void testSetAvailableSeatsClamping() {
        flight.setAvailableSeats(-10);
        assertEquals(0, flight.getAvailableSeats());

        flight.setAvailableSeats(999);
        assertEquals(2, flight.getAvailableSeats());
    }
}