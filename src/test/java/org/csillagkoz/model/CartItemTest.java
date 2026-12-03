package org.csillagkoz.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CartItemTest {

    @Test
    @DisplayName("Teljes adatokkal rendelkező kosárelem formázása és getterek")
    void testCompleteCartItem() {
        Destination mars = new Destination("Mars Kolónia Alpha", "PLANET", 180000, 0);
        Flight flight = new Flight("MARS-01", mars,
                LocalDateTime.now().plusDays(5),
                LocalDateTime.now().plusDays(3), 40);
        Passenger passenger = new Passenger("Kovács János", "AB123456", 30);

        CartItem item = new CartItem(flight, passenger, "ECONOMY", "1A", 180000);

        assertEquals(flight, item.getFlight());
        assertEquals(passenger, item.getPassenger());
        assertEquals("ECONOMY", item.getTravelClass());
        assertEquals("1A", item.getSeatNumber());
        assertEquals(180000.0, item.getPrice(), 0.01);
        assertEquals("Mars Kolónia Alpha | ECONOMY | Kovács János | 1A | 180000 Ft", item.toString());
    }

    @Test
    @DisplayName("toString biztonságosan kezeli a null járatot, célállomást és utast")
    void testCartItemToStringWithNulls() {
        CartItem allNull = new CartItem(null, null, "BUSINESS", "2B", 250000);
        assertEquals("Ismeretlen úti cél | BUSINESS | Ismeretlen utas | 2B | 250000 Ft", allNull.toString());

        Flight flightWithoutDest = new Flight("TEST-01", null,
                LocalDateTime.now().plusDays(2),
                LocalDateTime.now().plusDays(1), 10);
        Passenger passenger = new Passenger("Nagy Anna", "123456AB", 25);
        CartItem nullDestOnly = new CartItem(flightWithoutDest, passenger, "FIRST_CLASS", "1C", 400000);

        assertEquals("Ismeretlen úti cél | FIRST_CLASS | Nagy Anna | 1C | 400000 Ft", nullDestOnly.toString());
    }
}