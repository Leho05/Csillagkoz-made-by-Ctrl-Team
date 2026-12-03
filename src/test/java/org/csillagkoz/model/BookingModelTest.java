package org.csillagkoz.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class BookingModelTest {

    private BookingModel model;

    @BeforeEach
    void setUp() {
        model = new BookingModel();
    }

    @Test
    @DisplayName("Alapértelmezett értékek ellenőrzése példányosításkor")
    void testInitialState() {
        assertEquals("ticket-booking", model.getPreviousView());
        assertNotNull(model.getCart());
        assertTrue(model.getCart().isEmpty());
        assertEquals(0.0, model.getTotalPrice(), 0.01);
    }

    @Test
    @DisplayName("Összes foglalási és személyes adat getter/setter ellenőrzése")
    void testAllGettersAndSetters() {
        LocalDate flightDate = LocalDate.of(2026, 12, 24);
        LocalDate birthDate = LocalDate.of(1995, 5, 15);

        model.setPreviousView("payment");
        model.setDeparture("Föld (Budapest)");
        model.setDestination("Mars Kolónia Alpha");
        model.setFlightDate(flightDate);
        model.setPassengerType("ADULT");
        model.setSelectedClass("FIRST_CLASS");
        model.setSelectedSeat("1A");
        model.setLastName("Kovács");
        model.setFirstName("János");
        model.setBirthDate(birthDate);
        model.setPassportNumber("AB123456");
        model.setEmail("kovacs.janos@csillagkoz.hu");
        model.setPhone("+36301234567");

        assertEquals("payment", model.getPreviousView());
        assertEquals("Föld (Budapest)", model.getDeparture());
        assertEquals("Mars Kolónia Alpha", model.getDestination());
        assertEquals(flightDate, model.getFlightDate());
        assertEquals("ADULT", model.getPassengerType());
        assertEquals("FIRST_CLASS", model.getSelectedClass());
        assertEquals("1A", model.getSelectedSeat());
        assertEquals("Kovács", model.getLastName());
        assertEquals("János", model.getFirstName());
        assertEquals(birthDate, model.getBirthDate());
        assertEquals("AB123456", model.getPassportNumber());
        assertEquals("kovacs.janos@csillagkoz.hu", model.getEmail());
        assertEquals("+36301234567", model.getPhone());
    }

    @Test
    @DisplayName("clearCurrentBooking minden mezőt alaphelyzetbe állít")
    void testClearCurrentBooking() {
        model.setPreviousView("personal-data");
        model.setDeparture("Föld");
        model.setDestination("Luna Bázis");
        model.setFlightDate(LocalDate.now().plusDays(10));
        model.setPassengerType("STUDENT");
        model.setSelectedClass("ECONOMY");
        model.setSelectedSeat("12C");
        model.setLastName("Nagy");
        model.setFirstName("Anna");
        model.setBirthDate(LocalDate.of(2002, 3, 10));
        model.setPassportNumber("123456AB");
        model.setEmail("anna@csillagkoz.hu");
        model.setPhone("06307654321");

        model.clearCurrentBooking();

        assertEquals("ticket-booking", model.getPreviousView());
        assertNull(model.getDeparture());
        assertNull(model.getDestination());
        assertNull(model.getFlightDate());
        assertNull(model.getPassengerType());
        assertNull(model.getSelectedClass());
        assertNull(model.getSelectedSeat());
        assertNull(model.getLastName());
        assertNull(model.getFirstName());
        assertNull(model.getBirthDate());
        assertNull(model.getPassportNumber());
        assertNull(model.getEmail());
        assertNull(model.getPhone());
    }

    @Test
    @DisplayName("Kosárműveletek (hozzáadás, null szűrés, összegzés, törlés, ürítés)")
    void testCartOperations() {
        Destination mars = new Destination("Mars Kolónia Alpha", "PLANET", 180000, 150000);
        Flight flight = new Flight("MARS-01", mars,
                LocalDateTime.now().plusDays(5),
                LocalDateTime.now().plusDays(3), 40);
        Passenger passenger = new Passenger("Kovács János", "AB123456", 30);

        CartItem item1 = new CartItem(flight, passenger, "ECONOMY", "1A", 180000.0);
        CartItem item2 = new CartItem(flight, passenger, "BUSINESS", "2B", 270000.0);

        model.addToCart(null);
        assertEquals(0, model.getCart().size());

        model.addToCart(item1);
        model.addToCart(item2);
        assertEquals(2, model.getCart().size());
        assertEquals(450000.0, model.getTotalPrice(), 0.01);

        model.removeFromCart(item1);
        assertEquals(1, model.getCart().size());
        assertEquals(270000.0, model.getTotalPrice(), 0.01);

        model.clearCart();
        assertTrue(model.getCart().isEmpty());
        assertEquals(0.0, model.getTotalPrice(), 0.01);
    }
}