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
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class DoubleBookingAndRollbackDefectTest {

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUpIsolatedDb() {
        Path dbFile = tempDir.resolve("test_defects.db");
        Database.setDbUrl("jdbc:sqlite:" + dbFile.toAbsolutePath());
        Database.initDatabase();
    }

    @AfterEach
    void restoreDefaultDbUrl() {
        Database.setDbUrl(Database.DEFAULT_DB_URL);
    }

    @Test
    @DisplayName("[HIBA] Dupla székfoglalás: ugyanarra a járatra és székre (1A) két utas is foglalhat")
    void testDuplicateSeatOnSameFlightShouldBeRejected_ExposesDefect() throws SQLException {
        FlightDao flightDao = new FlightDao();
        BookingService bookingService = new BookingService();
        Flight flight = flightDao.getAllFlights().get(0);

        Passenger firstPassenger = new Passenger("Kovács János", "AA111111", 32);
        Passenger secondPassenger = new Passenger("Nagy Anna", "BB222222", 29);

        Ticket firstTicket = new Ticket("TKT-DUP-1", firstPassenger, flight, "ECONOMY", 180000, "1A");
        Ticket secondTicket = new Ticket("TKT-DUP-2", secondPassenger, flight, "ECONOMY", 180000, "1A");

        assertTrue(bookingService.processBooking(firstPassenger, firstTicket, flight, 0));

        boolean secondBookingSucceeded = bookingService.processBooking(secondPassenger, secondTicket, flight, 0);
        assertFalse(secondBookingSucceeded,
                "HIBAFELTÁRÁS: Ugyanarra a járatra (" + flight.getFlightId() + ") és székre (1A) nem szabadna két jegyet foglalni!");
    }

    @Test
    @DisplayName("[HIBA] Sikertelen kosár-tranzakció (rollback) után a memóriában lévő Flight szabad helyei nem állnak vissza")
    void testCartRollbackShouldRestoreInMemoryFlightSeats_ExposesDefect() throws SQLException {
        Destination dest = new Destination("Pluto Kutatóbázis", "PLANET", 400000, 0);
        Flight oneSeatFlight = new Flight("PLUTO-2026-01", dest,
                LocalDateTime.now().plusDays(15), LocalDateTime.now().plusDays(13), 1);
        new FlightDao().saveFlight(oneSeatFlight);

        CartItem item1 = new CartItem(oneSeatFlight, new Passenger("Utas Egy", "CC111111", 25), "ECONOMY", "1A", 400000);
        CartItem item2 = new CartItem(oneSeatFlight, new Passenger("Utas Kettő", "DD222222", 26), "ECONOMY", "1B", 400000);

        BookingService bookingService = new BookingService();
        boolean committed = bookingService.processCartBooking(Arrays.asList(item1, item2));

        assertFalse(committed, "A 2. jegynél el kell buknia a foglalásnak, mert csak 1 szabad hely volt.");
        assertEquals(1, oneSeatFlight.getAvailableSeats(),
                "HIBAFELTÁRÁS: Az adatbázis visszagördült (rollback), de a memóriában lévő Flight objektum szabad helyei 0-n maradtak!");
    }
}