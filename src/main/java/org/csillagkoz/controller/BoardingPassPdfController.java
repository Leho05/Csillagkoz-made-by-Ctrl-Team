package org.csillagkoz.controller;

import org.csillagkoz.model.BookingModel;
import org.csillagkoz.model.CartItem;
import org.csillagkoz.model.Flight;
import org.csillagkoz.model.Passenger;
import org.csillagkoz.model.Ticket;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Fancy PDF beszállókártya-generátor a controller csomagban.
 * Külső függőség (pom.xml módosítás) és model/service/database/visual módosítás nélkül működik.
 */
public class BoardingPassPdfController {

    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");
    private static final Map<CartItem, ExtraBookingDetails> CART_DETAILS = new IdentityHashMap<>();

    private static final class ExtraBookingDetails {
        private final String departure;
        private final String passengerType;
        private final String email;
        private final String phone;

        private ExtraBookingDetails(String departure, String passengerType, String email, String phone) {
            this.departure = departure;
            this.passengerType = passengerType;
            this.email = email;
            this.phone = phone;
        }
    }

    public static void rememberCartItemDetails(CartItem item, String departure, String passengerType,
                                               String email, String phone) {
        if (item == null) {
            return;
        }
        CART_DETAILS.put(item, new ExtraBookingDetails(departure, passengerType, email, phone));
    }

    public static void forgetCartItemDetails(CartItem item) {
        if (item != null) {
            CART_DETAILS.remove(item);
        }
    }

    public static void clearCartItemDetails(Collection<CartItem> items) {
        if (items == null) {
            return;
        }
        for (CartItem item : items) {
            CART_DETAILS.remove(item);
        }
    }

    public File generateBoardingPass(Ticket ticket, BookingModel model, String departureOverride) throws IOException {
        return generateBoardingPass(ticket, model, departureOverride, null);
    }

    public File generateBoardingPass(Ticket ticket, BookingModel model, String departureOverride,
                                     CartItem cartItem) throws IOException {
        if (ticket == null) {
            throw new IllegalArgumentException("A jegy adatai nem lehetnek üresek.");
        }

        ExtraBookingDetails extra = (cartItem != null) ? CART_DETAILS.get(cartItem) : null;

        Path outputDir = Paths.get("jegyek");
        Files.createDirectories(outputDir);

        String safeTicketId = (ticket.getTicketId() != null && !ticket.getTicketId().isBlank())
                ? ticket.getTicketId().replaceAll("[^a-zA-Z0-9_-]", "_")
                : "URJEGY_" + System.currentTimeMillis();

        File outputFile = outputDir.resolve(safeTicketId + ".pdf").toFile();

        StringBuilder sb = new StringBuilder();

        // Külső keret és világos űrkártya háttér
        drawFilledRect(sb, 34, 62, 527, 748, 0.96, 0.98, 1.00);
        drawStrokedRect(sb, 34, 62, 527, 748, 1.5, 0.12, 0.58, 0.74);

        // 1. Fejléc banner
        drawFilledRect(sb, 34, 730, 527, 80, 0.05, 0.10, 0.22);
        drawFilledRect(sb, 34, 726, 527, 4, 0.08, 0.72, 0.86);

        drawText(sb, "F2", 17, 52, 778, 1.0, 1.0, 1.0, "CSILLAGKOZ LEGITARSASAG");
        drawText(sb, "F1", 9, 52, 758, 0.62, 0.90, 0.96, "INTERGALAKTIKUS BESZALLOKARTYA  •  BOARDING PASS");
        drawText(sb, "F2", 9, 412, 778, 0.96, 0.78, 0.20, "JEGYAZONOSITO");
        drawText(sb, "F2", 11, 412, 758, 1.0, 1.0, 1.0, safe(ticket.getTicketId(), "TKT-000000"));

        // 2. Útvonal és járat blokk
        Flight flight = ticket.getFlight();
        String fallbackDeparture = firstNonBlank(
                departureOverride,
                extra != null ? extra.departure : null,
                model != null ? model.getDeparture() : null
        );
        String departure = safe(fallbackDeparture, "Fold (Terra Kozpont)");

        String fallbackDest = firstNonBlank(
                (flight != null && flight.getDestination() != null) ? flight.getDestination().getName() : null,
                model != null ? model.getDestination() : null
        );
        String destination = safe(fallbackDest, "Ismeretlen cel");

        String flightId = (flight != null) ? safe(flight.getFlightId(), "CSK-001") : "CSK-001";
        String depTime = (flight != null && flight.getDepartureTime() != null)
                ? formatDateTime(flight.getDepartureTime())
                : formatDateTime(ticket.getBookingDate());
        String status = (flight != null) ? safe(flight.getStatus(), "MEGEROSITVE") : "MEGEROSITVE";

        drawFilledRect(sb, 50, 632, 495, 80, 1.0, 1.0, 1.0);
        drawStrokedRect(sb, 50, 632, 495, 80, 1.0, 0.78, 0.86, 0.93);

        drawText(sb, "F2", 8, 64, 694, 0.40, 0.48, 0.58, "INDULASI ALLOMAS");
        drawText(sb, "F2", 12, 64, 673, 0.05, 0.10, 0.22, departure);
        drawText(sb, "F1", 9, 64, 650, 0.35, 0.43, 0.53, "Indulas: " + depTime);

        drawText(sb, "F2", 14, 274, 673, 0.08, 0.65, 0.80, "===>");
        drawText(sb, "F2", 9, 270, 650, 0.38, 0.46, 0.56, flightId);

        drawText(sb, "F2", 8, 355, 694, 0.40, 0.48, 0.58, "CELALLOMAS");
        drawText(sb, "F2", 12, 355, 673, 0.05, 0.10, 0.22, destination);
        drawText(sb, "F1", 9, 355, 650, 0.07, 0.56, 0.32, "Jarat allapot: " + status);

        // 3. Utas- és jegyinformációk (3x2 kártya)
        Passenger passenger = ticket.getPassenger();
        String pName = (passenger != null) ? safe(passenger.getName(), "-") : "-";
        String pId = (passenger != null) ? safe(passenger.getGalacticId(), "-") : "-";
        int ageVal = (passenger != null) ? passenger.getAge() : 0;
        String ageText = ageVal > 0
                ? (ageVal + " ev" + (ageVal < 18 ? " (Kiskoru)" : ""))
                : "-";
        String cabinText = formatTravelClass(ticket.getTravelClass());
        String seatText = safe(ticket.getSeatNumber(), "N/A");
        String priceText = String.format(Locale.US, "%.0f Ft", ticket.getFinalPrice());

        drawBox(sb, 50, 554, 158, 64, "UTAS NEVE", pName);
        drawBox(sb, 218, 554, 159, 64, "OKMANYSZAM / ID", pId);
        drawBox(sb, 387, 554, 158, 64, "ELETKOR", ageText);

        drawBox(sb, 50, 480, 158, 64, "KABINOSZTALY", cabinText);
        drawBox(sb, 218, 480, 159, 64, "ULOHELY", seatText);
        drawBox(sb, 387, 480, 158, 64, "FIZETETT OSSZEG", priceText);

        // Kapcsolattartási és utastípus sáv (kosaras jegyeknél is az extra adatból)
        String email = safe(firstNonBlank(
                extra != null ? extra.email : null,
                model != null ? model.getEmail() : null
        ), "-");
        String phone = safe(firstNonBlank(
                extra != null ? extra.phone : null,
                model != null ? model.getPhone() : null
        ), "-");
        String pType = safe(firstNonBlank(
                extra != null ? extra.passengerType : null,
                model != null ? model.getPassengerType() : null
        ), inferPassengerTypeFromAge(ageVal));

        drawBox(sb, 50, 412, 185, 56, "E-MAIL CIM", email);
        drawBox(sb, 245, 412, 150, 56, "TELEFONSZAM", phone);
        drawBox(sb, 405, 412, 140, 56, "UTASTIPUS", pType);

        // 4. Törvényes képviselő blokk (ha kiskorú az utas és van képviselői adat)
        String gName = firstNonBlank(
                passenger != null ? passenger.getGuardianName() : null,
                model != null ? model.getGuardianFullName() : null
        );
        String gDoc = firstNonBlank(
                passenger != null ? passenger.getGuardianId() : null,
                model != null ? model.getGuardianPassportNumber() : null
        );
        String gPhone = firstNonBlank(
                passenger != null ? passenger.getGuardianPhone() : null,
                model != null ? model.getGuardianPhone() : null
        );
        String gEmail = firstNonBlank(
                passenger != null ? passenger.getGuardianEmail() : null,
                model != null ? model.getGuardianEmail() : null
        );
        String gDocType = (model != null && "IDCARD".equalsIgnoreCase(model.getGuardianIdType()))
                ? "SZEMELYI IG. SZAM"
                : "OKMANYSZAM";

        boolean showGuardian = (passenger != null && passenger.isMinor())
                || (gName != null && !gName.isBlank());

        if (showGuardian) {
            drawFilledRect(sb, 50, 276, 495, 122, 1.0, 0.98, 0.91);
            drawStrokedRect(sb, 50, 276, 495, 122, 1.2, 0.86, 0.66, 0.14);

            drawText(sb, "F2", 9, 64, 380, 0.62, 0.40, 0.0,
                    "TORVENYES KEPVISELO ADATAI (18 EV ALATTI UTAS)");

            drawText(sb, "F2", 8, 64, 358, 0.42, 0.46, 0.52, "KEPVISELO NEVE:");
            drawText(sb, "F2", 10, 64, 343, 0.05, 0.10, 0.22, safe(gName, "-"));

            drawText(sb, "F2", 8, 305, 358, 0.42, 0.46, 0.52, gDocType + ":");
            drawText(sb, "F2", 10, 305, 343, 0.05, 0.10, 0.22, safe(gDoc, "-"));

            drawText(sb, "F2", 8, 64, 313, 0.42, 0.46, 0.52, "TELEFONSZAM:");
            drawText(sb, "F2", 10, 64, 298, 0.05, 0.10, 0.22, safe(gPhone, "-"));

            drawText(sb, "F2", 8, 305, 313, 0.42, 0.46, 0.52, "E-MAIL CIM:");
            drawText(sb, "F2", 10, 305, 298, 0.05, 0.10, 0.22, safe(gEmail, "-"));
        }

        // 5. Letépővonal, vonalkód és lábléc
        drawDashedLine(sb, 34, 238, 561, 238);
        drawText(sb, "F1", 8, 224, 244, 0.45, 0.52, 0.62, "BESZALLOKAPU ELLENORZO SZELVENY");

        String codeBasis = safe(ticket.getTicketId(), "CSK-BOARDING") + "-" + flightId + "-" + seatText;
        double barX = 112;
        for (int i = 0; i < 72; i++) {
            int ch = codeBasis.charAt(i % codeBasis.length());
            double barW = ((ch + i * 3) % 3 == 0) ? 3.2 : 1.5;
            if (i % 2 == 0) {
                drawFilledRect(sb, barX, 150, barW, 50, 0.05, 0.10, 0.22);
            } else {
                drawFilledRect(sb, barX, 150, barW, 50, 0.08, 0.65, 0.80);
            }
            barX += barW + 2.2;
            if (barX > 482) {
                break;
            }
        }

        drawText(sb, "F2", 10, 155, 128, 0.05, 0.10, 0.22,
                safe(ticket.getTicketId(), "TKT-000000") + "   •   Kiallitva: " + formatDateTime(ticket.getBookingDate()));
        drawText(sb, "F1", 8, 124, 98, 0.38, 0.46, 0.56,
                "Erkezes a csillagkapuhoz legkesobb indulas elott 60 perccel. Biztonsagos utazast kivanunk!");

        byte[] pdfBytes = buildSinglePagePdf(sb.toString());
        try (FileOutputStream fos = new FileOutputStream(outputFile)) {
            fos.write(pdfBytes);
        }

        return outputFile;
    }

    public void openPdfFiles(List<File> files) {
        if (files == null || files.isEmpty()) {
            return;
        }
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        for (File file : files) {
            if (file == null || !file.exists()) {
                continue;
            }
            try {
                if (os.contains("win")) {
                    new ProcessBuilder("cmd", "/c", "start", "\"\"", file.getAbsolutePath()).start();
                } else if (os.contains("mac")) {
                    new ProcessBuilder("open", file.getAbsolutePath()).start();
                } else {
                    new ProcessBuilder("xdg-open", file.getAbsolutePath()).start();
                }
            } catch (IOException e) {
                System.err.println("Nem sikerült megnyitni a PDF-et (" + file.getName() + "): " + e.getMessage());
            }
        }
    }

    private String inferPassengerTypeFromAge(int age) {
        if (age > 0 && age < 18) {
            return "Gyermek / Diák";
        }
        if (age >= 65) {
            return "Nyugdíjas";
        }
        return "Teljes árú (Felnőtt)";
    }

    private void drawBox(StringBuilder sb, double x, double y, double w, double h, String label, String value) {
        drawFilledRect(sb, x, y, w, h, 1.0, 1.0, 1.0);
        drawStrokedRect(sb, x, y, w, h, 0.9, 0.78, 0.86, 0.93);
        drawText(sb, "F2", 8, x + 9, y + h - 18, 0.42, 0.50, 0.60, label);
        drawText(sb, "F2", 10, x + 9, y + 16, 0.05, 0.10, 0.22, truncate(value, 28));
    }

    private String formatTravelClass(String travelClass) {
        if (travelClass == null) {
            return "ECONOMY";
        }
        switch (travelClass.toUpperCase(Locale.ROOT)) {
            case "FIRST_CLASS":
                return "FIRST CLASS (Elso)";
            case "BUSINESS":
                return "BUSINESS (Masod)";
            default:
                return "ECONOMY (Harmad)";
        }
    }

    private void drawFilledRect(StringBuilder sb, double x, double y, double w, double h,
                                double r, double g, double b) {
        sb.append(String.format(Locale.US, "q %.3f %.3f %.3f rg %.2f %.2f %.2f %.2f re f Q\n", r, g, b, x, y, w, h));
    }

    private void drawStrokedRect(StringBuilder sb, double x, double y, double w, double h, double lineWidth,
                                 double r, double g, double b) {
        sb.append(String.format(Locale.US, "q %.2f w %.3f %.3f %.3f RG %.2f %.2f %.2f %.2f re S Q\n",
                lineWidth, r, g, b, x, y, w, h));
    }

    private void drawDashedLine(StringBuilder sb, double x1, double y1, double x2, double y2) {
        sb.append(String.format(Locale.US, "q 1.0 w [4 4] 0 d 0.52 0.62 0.72 RG %.2f %.2f m %.2f %.2f l S Q\n",
                x1, y1, x2, y2));
    }

    private void drawText(StringBuilder sb, String fontKey, int fontSize, double x, double y,
                          double r, double g, double b, String rawText) {
        String encoded = encodePdfText(rawText);
        sb.append(String.format(Locale.US, "BT /%s %d Tf %.3f %.3f %.3f rg %.2f %.2f Td (%s) Tj ET\n",
                fontKey, fontSize, r, g, b, x, y, encoded));
    }

    private String firstNonBlank(String primary, String secondary) {
        if (primary != null && !primary.isBlank()) {
            return primary.trim();
        }
        if (secondary != null && !secondary.isBlank()) {
            return secondary.trim();
        }
        return null;
    }

    private String firstNonBlank(String a, String b, String c) {
        String first = firstNonBlank(a, b);
        return first != null ? first : firstNonBlank(c, null);
    }

    private String truncate(String text, int maxLen) {
        if (text == null || text.length() <= maxLen) {
            return text;
        }
        return text.substring(0, maxLen - 1) + ".";
    }

    private String safe(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }

    private String formatDateTime(LocalDateTime dt) {
        return dt != null ? dt.format(DATE_TIME_FMT) : "-";
    }

    private String encodePdfText(String text) {
        if (text == null) {
            return "";
        }
        String normalized = text
                .replace('ő', 'o').replace('Ő', 'O')
                .replace('ű', 'u').replace('Ű', 'U');

        StringBuilder out = new StringBuilder();
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (c == '\\' || c == '(' || c == ')') {
                out.append('\\').append(c);
            } else if (c >= 32 && c <= 126) {
                out.append(c);
            } else if (c <= 255) {
                out.append(String.format("\\%03o", (int) c));
            } else {
                out.append('?');
            }
        }
        return out.toString();
    }

    private byte[] buildSinglePagePdf(String contentStream) throws IOException {
        byte[] streamBytes = contentStream.getBytes(StandardCharsets.ISO_8859_1);
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();

        writeAscii(pdf, "%PDF-1.4\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                + "/Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "6 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n");
        pdf.write(streamBytes);
        writeAscii(pdf, "\nendstream\nendobj\n");

        int xrefStart = pdf.size();
        writeAscii(pdf, "xref\n0 " + (offsets.size() + 1) + "\n");
        writeAscii(pdf, "0000000000 65535 f \n");
        for (int offset : offsets) {
            writeAscii(pdf, String.format(Locale.US, "%010d 00000 n \n", offset));
        }

        writeAscii(pdf, "trailer\n<< /Size " + (offsets.size() + 1) + " /Root 1 0 R >>\n");
        writeAscii(pdf, "startxref\n" + xrefStart + "\n%%EOF\n");

        return pdf.toByteArray();
    }

    private void writeAscii(ByteArrayOutputStream out, String text) throws IOException {
        out.write(text.getBytes(StandardCharsets.ISO_8859_1));
    }
}