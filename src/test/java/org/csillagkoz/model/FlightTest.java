package org.csillagkoz.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class FlightTest {

    @Test
    @DisplayName("Járat létrehozása, minden getter és toString ellenőrzése")
    void testFlightGettersAndToString() {
        Destination mars = new Destination("Mars Kolónia Alpha", "PLANET", 180000, 150000);
        LocalDateTime departure = LocalDateTime.of(2026, 12, 20, 14, 30);
        LocalDateTime deadline = LocalDateTime.of(2026, 12, 18, 14, 30);

        Flight flight = new Flight("MARS-2026-01", mars, departure, deadline, 40);

        assertEquals("MARS-2026-01", flight.getFlightId());
        assertEquals(mars, flight.getDestination());
        assertEquals(departure, flight.getDepartureTime());
        assertEquals(deadline, flight.getBookingDeadline());
        assertEquals(40, flight.getMaxCapacity());
        assertEquals(40, flight.getAvailableSeats());
        assertEquals("FOGLALHATÓ", flight.getStatus());

        assertEquals(
                "Járat [MARS-2026-01] -> Cél: Mars Kolónia Alpha | Szabad helyek: 40/40 | Státusz: FOGLALHATÓ",
                flight.toString()
        );
    }

    @Test
    @DisplayName("bookSeat csökkenti a helyeket és megteléskor MEGTELT státuszra vált")
    void testBookSeatTransitions() {
        Destination luna = new Destination("Luna Bázis", "MOON", 65000, 50000);
        Flight flight = new Flight("LUNA-01", luna,
                LocalDateTime.now().plusDays(5),
                LocalDateTime.now().plusDays(3), 2);

        assertTrue(flight.bookSeat());
        assertEquals(1, flight.getAvailableSeats());
        assertEquals("FOGLALHATÓ", flight.getStatus());

        assertTrue(flight.bookSeat());
        assertEquals(0, flight.getAvailableSeats());
        assertEquals("MEGTELT", flight.getStatus());

        assertFalse(flight.bookSeat());
        assertEquals(0, flight.getAvailableSeats());
    }

    @Test
    @DisplayName("setAvailableSeats a [0, maxCapacity] tartományba korlátoz, setStatus módosítja a státuszt")
    void testSetAvailableSeatsClampingAndSetStatus() {
        Destination mars = new Destination("Mars Kolónia Alpha", "PLANET", 180000, 150000);
        Flight flight = new Flight("MARS-02", mars,
                LocalDateTime.now().plusDays(5),
                LocalDateTime.now().plusDays(3), 30);

        flight.setAvailableSeats(-10);
        assertEquals(0, flight.getAvailableSeats());

        flight.setAvailableSeats(100);
        assertEquals(30, flight.getAvailableSeats());

        flight.setAvailableSeats(15);
        assertEquals(15, flight.getAvailableSeats());

        flight.setStatus("TÖRÖLVE");
        assertEquals("TÖRÖLVE", flight.getStatus());
    }
}