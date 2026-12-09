package org.csillagkoz.service;

import org.csillagkoz.model.Destination;
import org.csillagkoz.model.Flight;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class BookingServiceTest {

    private BookingService bookingService;
    private Flight marsFlight;
    private Flight moonFlight;

    @BeforeEach
    void setUp() {
        bookingService = new BookingService();
        Destination mars = new Destination("Mars Kolónia Alpha", "PLANET", 100000, 0);
        Destination moon = new Destination("Luna Bázis (Hold)", "MOON", 100000, 0);

        marsFlight = new Flight("MARS-2026-01", mars,
                LocalDateTime.now().plusDays(10),
                LocalDateTime.now().plusDays(8), 40);

        moonFlight = new Flight("MOON-2026-01", moon,
                LocalDateTime.now().plusDays(10),
                LocalDateTime.now().plusDays(8), 50);
    }

    @Test
    @DisplayName("Bolygó járat, Economy osztály, felnőtt utas -> alapár")
    void testCalculatePrice_PlanetEconomyAdult() {
        double price = bookingService.calculateTicketPrice(
                marsFlight, "ECONOMY", "ADULT", LocalDate.of(1995, 5, 15));
        assertEquals(100000.0, price, 0.01);
    }

    @Test
    @DisplayName("Hold járat (-25%) + First Class (2.5x) szorzó")
    void testCalculatePrice_MoonFirstClassAdult() {
        // 100 000 * 0.75 * 2.5 = 187 500 Ft
        double price = bookingService.calculateTicketPrice(
                moonFlight, "FIRST_CLASS", "ADULT", LocalDate.of(1990, 1, 1));
        assertEquals(187500.0, price, 0.01);
    }

    @Test
    @DisplayName("Business osztály (1.5x) + Diák kedvezmény (-20%)")
    void testCalculatePrice_BusinessStudent() {
        // 100 000 * 1.5 * 0.8 = 120 000 Ft
        double price = bookingService.calculateTicketPrice(
                marsFlight, "BUSINESS", "STUDENT", LocalDate.of(2004, 3, 10));
        assertEquals(120000.0, price, 0.01);
    }

    @Test
    @DisplayName("Nyugdíjas kedvezmény (-30%)")
    void testCalculatePrice_SeniorDiscount() {
        double price = bookingService.calculateTicketPrice(
                marsFlight, "ECONOMY", "SENIOR", LocalDate.of(1955, 8, 20));
        assertEquals(70000.0, price, 0.01);
    }

    @Test
    @DisplayName("Gyermek kedvezmény (-50%) érvényes 18 év alatti életkorral")
    void testCalculatePrice_ChildValid() {
        LocalDate childBirth = LocalDate.now().minusYears(12);
        double price = bookingService.calculateTicketPrice(
                marsFlight, "ECONOMY", "CHILD", childBirth);
        assertEquals(50000.0, price, 0.01);
    }

    @Test
    @DisplayName("Gyermek kedvezmény kivételt dob felnőtt születési dátum esetén")
    void testCalculatePrice_ChildThrowsForAdult() {
        LocalDate adultBirth = LocalDate.now().minusYears(25);
        assertThrows(IllegalArgumentException.class, () ->
                bookingService.calculateTicketPrice(marsFlight, "ECONOMY", "CHILD", adultBirth)
        );
    }

    @Test
    @DisplayName("Null járat esetén IllegalArgumentException kivételt dob")
    void testCalculatePrice_NullFlightThrows() {
        assertThrows(IllegalArgumentException.class, () ->
                bookingService.calculateTicketPrice(null, "ECONOMY", "ADULT", LocalDate.of(1995, 5, 15))
        );
    }

    @Test
    @DisplayName("Gyermek életkor ellenőrzés határértékei (17 vs 18 év, null, jövőbeli dátum)")
    void testIsChildBoundaryCases() {
        assertTrue(bookingService.isChild(LocalDate.now().minusYears(17)));
        assertFalse(bookingService.isChild(LocalDate.now().minusYears(18)));
        assertFalse(bookingService.isChild(null));
        assertFalse(bookingService.isChild(LocalDate.now().plusYears(1)));
    }

    @Test
    @DisplayName("Járat foglalhatóságának ellenőrzése szabad helyek alapján")
    void testCanBookFlight() {
        assertTrue(bookingService.canBookFlight(marsFlight));

        marsFlight.setAvailableSeats(0);
        assertFalse(bookingService.canBookFlight(marsFlight));
        assertFalse(bookingService.canBookFlight(null));
    }

    @Test
    @DisplayName("Null célállomású járat esetén kivételt dob")
    void testCalculatePrice_NullDestinationThrows() {
        Flight flightWithoutDest = new Flight("EMPTY-01", null,
                LocalDateTime.now().plusDays(5),
                LocalDateTime.now().plusDays(3), 10);

        assertThrows(IllegalArgumentException.class, () ->
                bookingService.calculateTicketPrice(flightWithoutDest, "ECONOMY", "ADULT", LocalDate.of(1995, 5, 15))
        );
    }

    @Test
    @DisplayName("Null utazási osztály és null utastípus esetén az alapárral számol")
    void testCalculatePrice_NullClassAndPassengerType() {
        double price = bookingService.calculateTicketPrice(marsFlight, null, null, null);
        assertEquals(100000.0, price, 0.01);
    }

    @Test
    @DisplayName("Üres vagy null kosár foglalása azonnal false értékkel tér vissza")
    void testProcessCartBooking_EmptyOrNull() {
        assertFalse(bookingService.processCartBooking(null));
        assertFalse(bookingService.processCartBooking(java.util.Collections.emptyList()));
    }
    
    @Test
    @DisplayName("Pontos születésnapi határértékek: ma 0 éves és 18 év mínusz 1 nap még gyermek")
    void testIsChildExactBirthdayBoundaries() {
        assertTrue(bookingService.isChild(LocalDate.now()));
        assertTrue(bookingService.isChild(LocalDate.now().minusYears(18).plusDays(1)));
        assertFalse(bookingService.isChild(LocalDate.now().minusYears(18)));
    }

    @Test
    @DisplayName("Kis- és nagybetű-érzéketlen osztály és bolygótípus kezelés")
    void testCalculatePrice_CaseInsensitiveAndUnknownValues() {
        double moonLower = bookingService.calculateTicketPrice(
                moonFlight, "business", "student", LocalDate.of(2005, 1, 1));
        // 100 000 * 0.75 * 1.5 * 0.8 = 90 000 Ft
        assertEquals(90000.0, moonLower, 0.01);

        double fallbackMultipliers = bookingService.calculateTicketPrice(
                marsFlight, "UNKNOWN_CLASS", "UNKNOWN_TYPE", LocalDate.of(1990, 1, 1));
        assertEquals(100000.0, fallbackMultipliers, 0.01);
    }
}