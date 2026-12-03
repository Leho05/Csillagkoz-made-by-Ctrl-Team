package org.csillagkoz.database;

import org.csillagkoz.model.Destination;
import org.csillagkoz.model.Flight;
import org.csillagkoz.model.Passenger;
import org.csillagkoz.model.Ticket;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseDaoTest {

    @TempDir
    Path tempDir;

    private FlightDao flightDao;
    private PassengerDao passengerDao;
    private TicketDao ticketDao;

    @BeforeEach
    void setUp() {
        Path dbFile = tempDir.resolve("test_csillagkoz.db");
        Database.setDbUrl("jdbc:sqlite:" + dbFile.toAbsolutePath());
        flightDao = new FlightDao();
        passengerDao = new PassengerDao();
        ticketDao = new TicketDao();
    }

    @AfterEach
    void tearDown() {
        Database.setDbUrl(Database.DEFAULT_DB_URL);
    }

    @Test
    @DisplayName("Database.initDatabase létrehozza a táblákat, pótolja a hiányzó oszlopokat és feltölti az alapadatokat")
    void testInitDatabaseAndSchemaMigration() throws SQLException {
        try (Connection conn = Database.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE users (username TEXT PRIMARY KEY, password TEXT NOT NULL, role TEXT NOT NULL);");
        }

        Database.initDatabase();

        List<Flight> flights = flightDao.getAllFlights();
        assertEquals(10, flights.size());
    }

    @Test
    @DisplayName("FlightDao: járat mentése, lekérése, helyek frissítése és törlése")
    void testFlightDaoOperations() throws SQLException {
        Database.initDatabase();

        Destination dest = new Destination("Plútó Bázis", "PLANET", 450000, 400000);
        Flight customFlight = new Flight("PLUTO-01", dest,
                LocalDateTime.of(2026, 12, 30, 10, 0),
                LocalDateTime.of(2026, 12, 28, 10, 0), 5);

        flightDao.saveFlight(customFlight);

        List<Flight> allFlights = flightDao.getAllFlights();
        assertEquals(11, allFlights.size());

        customFlight.setAvailableSeats(0);
        customFlight.setStatus("MEGTELT");
        try (Connection conn = Database.getConnection()) {
            flightDao.updateSeats(conn, customFlight);
        }

        Flight updated = flightDao.getAllFlights().stream()
                .filter(f -> "PLUTO-01".equals(f.getFlightId()))
                .findFirst()
                .orElseThrow();
        assertEquals(0, updated.getAvailableSeats());
        assertEquals("MEGTELT", updated.getStatus());

        assertTrue(flightDao.deleteFlight("PLUTO-01"));
        assertFalse(flightDao.deleteFlight("NINCS-ILYEN-JARAT"));
    }

    @Test
    @DisplayName("PassengerDao: új utas mentése, meglévő frissítése és nem létező lekérdezése")
    void testPassengerDaoOperations() throws SQLException {
        Database.initDatabase();

        assertNull(passengerDao.getPassengerById("NEM-LETEZIK"));

        try (Connection conn = Database.getConnection()) {
            passengerDao.saveOrUpdatePassenger(conn, new Passenger("Kovács János", "AB123456", 30));
            Passenger saved = passengerDao.getPassengerById("AB123456");
            assertNotNull(saved);
            assertEquals("Kovács János", saved.getName());
            assertEquals(30, saved.getAge());

            passengerDao.saveOrUpdatePassenger(conn, new Passenger("Kovács Béla", "AB123456", 31));
            Passenger updated = passengerDao.getPassengerById("AB123456");
            assertNotNull(updated);
            assertEquals("Kovács Béla", updated.getName());
            assertEquals(31, updated.getAge());
        }
    }

    @Test
    @DisplayName("TicketDao: jegy mentése, foglalt székek, összesítés és törlés hely-visszaállítással")
    void testTicketDaoOperations() throws SQLException {
        Database.initDatabase();

        Destination mars = new Destination("Mars Kolónia Alpha", "PLANET", 180000, 150000);
        Flight flight = new Flight("MARS-TEST", mars,
                LocalDateTime.of(2026, 12, 20, 8, 0),
                LocalDateTime.of(2026, 12, 18, 8, 0), 1);
        flight.setAvailableSeats(0);
        flight.setStatus("MEGTELT");
        flightDao.saveFlight(flight);

        Passenger passenger = new Passenger("Nagy Anna", "123456AB", 26);

        try (Connection conn = Database.getConnection()) {
            passengerDao.saveOrUpdatePassenger(conn, passenger);
            ticketDao.saveTicket(conn, new Ticket("TKT-1", passenger, flight, "BUSINESS", 270000.0, "2A"));
            ticketDao.saveTicket(conn, new Ticket("TKT-2", passenger, flight, "BUSINESS", 270000.0, null));
        }

        List<String> occupied = ticketDao.getOccupiedSeats("Mars Kolónia Alpha", "BUSINESS");
        assertEquals(List.of("2A"), occupied);

        List<String> summaries = ticketDao.getAllBookingsSummary();
        assertEquals(2, summaries.size());
        assertTrue(summaries.stream().anyMatch(s -> s.contains("(Szék: 2A)")));
        assertTrue(summaries.stream().anyMatch(s -> s.contains("(Szék: -)")));

        assertTrue(ticketDao.deleteTicket("TKT-1"));
        assertFalse(ticketDao.deleteTicket("NINCS-ILYEN-JEGY"));

        Flight restoredFlight = flightDao.getAllFlights().stream()
                .filter(f -> "MARS-TEST".equals(f.getFlightId()))
                .findFirst()
                .orElseThrow();
        assertEquals(1, restoredFlight.getAvailableSeats());
        assertEquals("FOGLALHATÓ", restoredFlight.getStatus());
    }
}