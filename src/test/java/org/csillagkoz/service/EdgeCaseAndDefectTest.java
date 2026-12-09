package org.csillagkoz.service;

import org.csillagkoz.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class EdgeCaseAndDefectTest {

    private final BookingService bookingService = new BookingService();

    // --- PASSZOLÓ HATÁRÉRTÉK-TESZTEK ---

    @Test
    @DisplayName("Születésnapi határérték: 18 év mínusz 1 nap még gyermek, pontosan 18 évesen már felnőtt")
    void testExactEighteenthBirthdayBoundary() {
        LocalDate oneDayBeforeAdult = LocalDate.now().minusYears(18).plusDays(1);
        LocalDate exactEighteenthBirthday = LocalDate.now().minusYears(18);

        assertTrue(bookingService.isChild(oneDayBeforeAdult));
        assertFalse(bookingService.isChild(exactEighteenthBirthday));
    }

    @Test
    @DisplayName("Kis- és nagybetű-érzéketlen kabinosztály és Hold-kedvezmény kombináció")
    void testCaseInsensitivePricing() {
        Destination moon = new Destination("Luna Bázis (Hold)", "moon", 100000, 0);
        Flight flight = new Flight("MOON-1", moon,
                LocalDateTime.now().plusDays(10), LocalDateTime.now().plusDays(8), 20);

        // 100 000 * 0.75 (Hold) * 1.5 (business) * 0.8 (student) = 90 000 Ft
        double price = bookingService.calculateTicketPrice(flight, "business", "student", LocalDate.of(2005, 1, 1));
        assertEquals(90000.0, price, 0.01);
    }

    // --- SZÁNDÉKOSAN ELHASALÓ (VALÓS HIBÁKAT LELEPLEZŐ) TESZTEK ---

    @Test
    @DisplayName("[HIBA] SENIOR kedvezménynél nincs életkor-ellenőrzés (11 éves utas is megkapja a 30% kedvezményt)")
    void testSeniorDiscountShouldRejectUnderagePassenger_ExposesDefect() {
        Destination mars = new Destination("Mars Kolónia Alpha", "PLANET", 100000, 0);
        Flight flight = new Flight("MARS-1", mars,
                LocalDateTime.now().plusDays(10), LocalDateTime.now().plusDays(8), 20);
        LocalDate childBirthDate = LocalDate.now().minusYears(11);

        // A CHILD ág dob IllegalArgumentException-t felnőttre, de a SENIOR ágból hiányzik az életkor-validáció
        assertThrows(IllegalArgumentException.class,
                () -> bookingService.calculateTicketPrice(flight, "ECONOMY", "SENIOR", childBirthDate),
                "HIBAFELTÁRÁS: 11 éves utasnak nem szabadna SENIOR (nyugdíjas) kedvezményt adni!");
    }

    @Test
    @DisplayName("[HIBA] Flight.setAvailableSeats(0) nem állítja át a járat státuszát MEGTELT-re")
    void testSetAvailableSeatsZeroShouldMarkFlightFull_ExposesDefect() {
        Destination mars = new Destination("Mars Kolónia Alpha", "PLANET", 180000, 0);
        Flight flight = new Flight("MARS-1", mars,
                LocalDateTime.now().plusDays(10), LocalDateTime.now().plusDays(8), 5);

        flight.setAvailableSeats(0);

        assertEquals(0, flight.getAvailableSeats());
        assertEquals("MEGTELT", flight.getStatus(),
                "HIBAFELTÁRÁS: 0 szabad hely esetén a státusznak 'MEGTELT'-nek kellene lennie (mint a bookSeat()-nél)!");
    }

    @Test
    @DisplayName("[HIBA] Destination.toString() és Ticket.toString() NullPointerException-t dob null mezőkre")
    void testModelToStringNullSafety_ExposesDefect() {
        // A CartItem.toString() biztonságosan kezeli a null értékeket, de a Destination és Ticket nem
        CartItem safeCartItem = new CartItem(null, null, "ECONOMY", "1A", 50000);
        assertDoesNotThrow(safeCartItem::toString);

        Destination nullTypeDestination = new Destination("Ismeretlen Objektum", null, 50000, 0);
        assertDoesNotThrow(nullTypeDestination::toString,
                "HIBAFELTÁRÁS: Destination.toString() NPE-t dob, ha a type mező null!");

        Ticket nullRefTicket = new Ticket("TKT-1", null, null, "ECONOMY", 50000, "1A");
        assertDoesNotThrow(nullRefTicket::toString,
                "HIBAFELTÁRÁS: Ticket.toString() NPE-t dob, ha a passenger vagy flight null!");
    }

    @Test
    @DisplayName("[HIBA] Passenger konstruktor elfogad negatív életkort és kiskorúnak tekinti")
    void testNegativePassengerAgeValidation_ExposesDefect() {
        assertThrows(IllegalArgumentException.class,
                () -> new Passenger("Teszt Elek", "AB123456", -5),
                "HIBAFELTÁRÁS: A Passenger nem utasítja el a negatív életkort!");
    }
}