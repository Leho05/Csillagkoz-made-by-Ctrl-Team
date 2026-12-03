package org.csillagkoz.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TicketTest {

    @Test
    @DisplayName("Ticket létrehozása, getterek és szöveges formázás ellenőrzése")
    void testTicketCreationAndToString() {
        Destination dest = new Destination("Mars Kolónia Alpha", "PLANET", 180000, 0);
        Flight flight = new Flight("MARS-2026-01", dest,
                LocalDateTime.now().plusDays(10),
                LocalDateTime.now().plusDays(8), 40);
        Passenger passenger = new Passenger("Kovács János", "AB123456", 30);

        Ticket ticket = new Ticket("TKT-1001", passenger, flight, "BUSINESS", 270000.0, "2A");

        assertEquals("TKT-1001", ticket.getTicketId());
        assertEquals(passenger, ticket.getPassenger());
        assertEquals(flight, ticket.getFlight());
        assertEquals("BUSINESS", ticket.getTravelClass());
        assertEquals(270000.0, ticket.getFinalPrice(), 0.01);
        assertEquals("2A", ticket.getSeatNumber());
        assertNotNull(ticket.getBookingDate());

        assertEquals(
                "Jegy #TKT-1001 | Utas: Kovács János | Cél: Mars Kolónia Alpha | Osztály: BUSINESS | Ár: 270000.0 💳",
                ticket.toString()
        );
    }
}