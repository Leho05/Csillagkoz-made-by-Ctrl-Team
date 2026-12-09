package org.csillagkoz.controller;

import org.csillagkoz.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class BoardingPassPdfControllerTest {

    private final BoardingPassPdfController controller = new BoardingPassPdfController();

    @Test
    @DisplayName("Null jegy átadásakor IllegalArgumentException kivételt dob")
    void testGenerateBoardingPass_NullTicketThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> controller.generateBoardingPass(null, new BookingModel(), null));
    }

    @Test
    @DisplayName("Felnőtt utas PDF beszállókártyája érvényes PDF fejléccel és ékezetkódolással készül el")
    void testGenerateBoardingPass_AdultWinAnsiEncoding() throws IOException {
        Destination dest = new Destination("Tycho Kráter Kutatóközpont (Hold)", "MOON", 75000, 0);
        Flight flight = new Flight("MOON-2026-02", dest,
                LocalDateTime.of(2026, 11, 18, 16, 0),
                LocalDateTime.of(2026, 11, 16, 16, 0), 45);
        Passenger adult = new Passenger("Őry Ürge Ádám", "AB123456", 32);
        String ticketId = "TEST-ADULT-" + System.nanoTime();
        Ticket ticket = new Ticket(ticketId, adult, flight, "FIRST_CLASS", 187500.0, "1A");

        File pdfFile = null;
        try {
            pdfFile = controller.generateBoardingPass(ticket, null, "Föld (Terra Központ)");
            assertTrue(pdfFile.exists());
            assertTrue(pdfFile.length() > 500);

            String rawPdf = Files.readString(pdfFile.toPath(), StandardCharsets.ISO_8859_1);
            assertTrue(rawPdf.startsWith("%PDF-1.4"));
            assertTrue(rawPdf.contains("%%EOF"));
            assertTrue(rawPdf.contains(ticketId));
            // Ő (\201), Ü (\334), Á (\301), á (\341) WinAnsi oktális kódolás ellenőrzése
            assertTrue(rawPdf.contains("\\201ry \\334rge \\301d\\341m"));
            assertFalse(rawPdf.contains("KÉPVISELŐ"));
        } finally {
            if (pdfFile != null && pdfFile.exists()) {
                Files.deleteIfExists(pdfFile.toPath());
            }
        }
    }

    @Test
    @DisplayName("Kiskorú utas és kosárelem extra adatai megjelennek a generált PDF-ben")
    void testGenerateBoardingPass_MinorAndCartDetails() throws IOException {
        Destination dest = new Destination("Mars Kolónia Alpha", "PLANET", 180000, 0);
        Flight flight = new Flight("MARS-2026-01", dest,
                LocalDateTime.of(2026, 11, 10, 8, 0),
                LocalDateTime.of(2026, 11, 8, 8, 0), 40);
        Passenger minor = new Passenger("Kis Béla", "CD654321", 14);
        minor.setGuardianName("Kis Gábor");
        minor.setGuardianId("AB998877");
        minor.setGuardianPhone("+36301234567");
        minor.setGuardianEmail("gabor@csillagkoz.hu");

        CartItem cartItem = new CartItem(flight, minor, "ECONOMY", "3B", 90000.0);
        BoardingPassPdfController.rememberCartItemDetails(
                cartItem, "Hold (Luna Bázis)", "Gyermek / Diák", "bela@csillagkoz.hu", "+36207654321");

        String ticketId = "TEST-MINOR-" + System.nanoTime();
        Ticket ticket = new Ticket(ticketId, minor, flight, "ECONOMY", 90000.0, "3B");

        File pdfFile = null;
        try {
            pdfFile = controller.generateBoardingPass(ticket, null, null, cartItem);
            String rawPdf = Files.readString(pdfFile.toPath(), StandardCharsets.ISO_8859_1);

            assertTrue(rawPdf.contains("Kis G\\341bor"));
            assertTrue(rawPdf.contains("AB998877"));
            assertTrue(rawPdf.contains("bela@csillagkoz.hu"));
            assertTrue(rawPdf.contains("Hold \\(Luna B\\341zis\\)"));
        } finally {
            BoardingPassPdfController.clearCartItemDetails(Collections.singletonList(cartItem));
            if (pdfFile != null && pdfFile.exists()) {
                Files.deleteIfExists(pdfFile.toPath());
            }
        }
    }
}