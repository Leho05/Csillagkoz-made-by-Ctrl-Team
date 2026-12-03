package org.csillagkoz.database;

import org.csillagkoz.model.*;
import org.csillagkoz.service.BookingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BookingServiceDatabaseTest {

    @TempDir
    Path tempDir;

    private BookingService bookingService;
    private FlightDao flightDao;
    private PassengerDao passengerDao;
    private TicketDao ticketDao;

    @BeforeEach
    void setUp() {
        Path dbFile = tempDir.resolve("test_booking_service.db");
        Database.setDbUrl("jdbc:sqlite:" + dbFile.toAbsolutePath());
        Database.initDatabase();

        bookingService = new BookingService();
        flightDao = new FlightDao();
        passengerDao = new PassengerDao();
        ticketDao = new TicketDao();
    }

    @AfterEach
    void tearDown() {
        Database.setDbUrl(Database.DEFAULT_DB_URL);
    }

    @Test
    @DisplayName("processBooking sikeres foglaláskor menti az utast, a jegyet és csökkenti a szabad helyeket")
    void testProcessBookingSuccess() throws SQLException {
        Flight marsFlight = flightDao.getAllFlights().stream()
                .filter(f -> "MARS-2026-01".equals(f.getFlightId()))
                .findFirst()
                .orElseThrow();
        int initialSeats = marsFlight.getAvailableSeats();

        Passenger passenger = new Passenger("Kovács János", "AB123456", 30);
        Ticket ticket = new Ticket("TKT-SINGLE-1", passenger, marsFlight, "ECONOMY", 180000.0, "3A");

        boolean result = bookingService.processBooking(passenger, ticket, marsFlight, 1);

        assertTrue(result);
        assertEquals(initialSeats - 1, marsFlight.getAvailableSeats());
        assertNotNull(passengerDao.getPassengerById("AB123456"));
        assertEquals(List.of("3A"), ticketDao.getOccupiedSeats("Mars Kolónia Alpha", "ECONOMY"));
    }

    @Test
    @DisplayName("processBooking megtelt járat esetén false-t ad vissza és visszavonja a tranzakciót")
    void testProcessBookingRollbackWhenFull() throws SQLException {
        Destination dest = new Destination("Teszt Bolygó", "PLANET", 100000, 80000);
        Flight fullFlight = new Flight("FULL-01", dest,
                LocalDateTime.now().plusDays(5),
                LocalDateTime.now().plusDays(3), 1);
        fullFlight.bookSeat(); // 0 szabad hely marad
        flightDao.saveFlight(fullFlight);

        Passenger passenger = new Passenger("Nagy Anna", "999999AA", 25);
        Ticket ticket = new Ticket("TKT-FAIL-1", passenger, fullFlight, "ECONOMY", 100000.0, "1A");

        boolean result = bookingService.processBooking(passenger, ticket, fullFlight, 1);

        assertFalse(result);
        assertNull(passengerDao.getPassengerById("999999AA"));
        assertTrue(ticketDao.getOccupiedSeats("Teszt Bolygó", "ECONOMY").isEmpty());
    }

    @Test
    @DisplayName("processCartBooking több jegyet ment egy tranzakcióban és frissíti a helyeket")
    void testProcessCartBookingSuccess() throws SQLException {
        Flight lunaFlight = flightDao.getAllFlights().stream()
                .filter(f -> "MOON-2026-01".equals(f.getFlightId()))
                .findFirst()
                .orElseThrow();
        int initialSeats = lunaFlight.getAvailableSeats();

        Passenger p1 = new Passenger("Szabó Éva", "111111AA", 28);
        Passenger p2 = new Passenger("Szabó Péter", "222222BB", 32);

        List<CartItem> cart = List.of(
                new CartItem(lunaFlight, p1, "BUSINESS", "1A", 73125.0),
                new CartItem(lunaFlight, p2, "BUSINESS", "1B", 73125.0)
        );

        boolean result = bookingService.processCartBooking(cart);

        assertTrue(result);
        assertEquals(initialSeats - 2, lunaFlight.getAvailableSeats());
        assertEquals(2, ticketDao.getOccupiedSeats("Luna Bázis (Hold)", "BUSINESS").size());
    }

    @Test
    @DisplayName("processCartBooking visszavonja az egész kosarat, ha a második jegyre már nincs hely")
    void testProcessCartBookingRollbackOnInsufficientSeats() throws SQLException {
        Destination dest = new Destination("Mini Hold", "MOON", 80000, 60000);
        Flight oneSeatFlight = new Flight("MINI-01", dest,
                LocalDateTime.now().plusDays(4),
                LocalDateTime.now().plusDays(2), 1);
        flightDao.saveFlight(oneSeatFlight);

        Passenger p1 = new Passenger("Tóth Gábor", "333333CC", 40);
        Passenger p2 = new Passenger("Tóth Eszter", "444444DD", 38);

        List<CartItem> cart = List.of(
                new CartItem(oneSeatFlight, p1, "ECONOMY", "1A", 60000.0),
                new CartItem(oneSeatFlight, p2, "ECONOMY", "1B", 60000.0)
        );

        boolean result = bookingService.processCartBooking(cart);

        assertFalse(result);
        // Az első jegy és utas mentése is visszavonásra került a rollback miatt
        assertNull(passengerDao.getPassengerById("333333CC"));
        assertTrue(ticketDao.getOccupiedSeats("Mini Hold", "ECONOMY").isEmpty());

        Flight dbFlight = flightDao.getAllFlights().stream()
                .filter(f -> "MINI-01".equals(f.getFlightId()))
                .findFirst()
                .orElseThrow();
        assertEquals(1, dbFlight.getAvailableSeats());
        assertEquals("FOGLALHATÓ", dbFlight.getStatus());
    }
}