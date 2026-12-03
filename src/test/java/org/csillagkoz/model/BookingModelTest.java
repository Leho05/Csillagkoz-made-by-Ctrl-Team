package org.csillagkoz.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class BookingModelTest {

    private BookingModel model;
    private Flight flight;
    private Passenger passenger;

    @BeforeEach
    void setUp() {
        model = new BookingModel();
        Destination mars = new Destination("Mars Kolónia Alpha", "PLANET", 180000, 0);
        flight = new Flight("MARS-01", mars,
                LocalDateTime.now().plusDays(10),
                LocalDateTime.now().plusDays(8), 40);
        passenger = new Passenger("Kovács János", "AB123456", 30);
    }

    @Test
    @DisplayName("Kosárba tétel, összár számítás és elem eltávolítása")
    void testCartOperations() {
        CartItem item1 = new CartItem(flight, passenger, "ECONOMY", "1A", 180000);
        CartItem item2 = new CartItem(flight, passenger, "BUSINESS", "1B", 270000);

        model.addToCart(item1);
        model.addToCart(item2);
        model.addToCart(null); // null nem kerülhet be

        assertEquals(2, model.getCart().size());
        assertEquals(450000.0, model.getTotalPrice(), 0.01);

        model.removeFromCart(item1);
        assertEquals(1, model.getCart().size());
        assertEquals(270000.0, model.getTotalPrice(), 0.01);

        model.clearCart();
        assertTrue(model.getCart().isEmpty());
        assertEquals(0.0, model.getTotalPrice(), 0.01);
    }

    @Test
    @DisplayName("clearCurrentBooking törli az aktuális űrlapadatokat, de meghagyja a kosarat")
    void testClearCurrentBookingPreservesCart() {
        model.setDestination("Mars Kolónia Alpha");
        model.setLastName("Kovács");
        model.setBirthDate(LocalDate.of(1995, 5, 15));
        model.setSelectedSeat("2A");
        model.addToCart(new CartItem(flight, passenger, "ECONOMY", "1A", 180000));

        model.clearCurrentBooking();

        assertNull(model.getDestination());
        assertNull(model.getLastName());
        assertNull(model.getBirthDate());
        assertNull(model.getSelectedSeat());
        assertEquals("ticket-booking", model.getPreviousView());
        assertEquals(1, model.getCart().size());
    }
}