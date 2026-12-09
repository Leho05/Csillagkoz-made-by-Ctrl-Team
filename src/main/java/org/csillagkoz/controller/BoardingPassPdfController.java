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

public class BoardingPassPdfController {

    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");
    private static final Map<CartItem, ExtraBookingDetails> CART_DETAILS = new IdentityHashMap<>();

    // A4 méret pontokban: 595 x 842
    private static final double CARD_X = 34.0;
    private static final double CARD_W = 527.0;
    private static final double CARD_CENTER_X = CARD_X + (CARD_W / 2.0);
    private static final String HUNGARIAN_ENCODING =
            "<< /Type /Encoding /BaseEncoding /WinAnsiEncoding "
                    + "/Differences [129 /Ohungarumlaut 141 /Uhungarumlaut 143 /ohungarumlaut 144 /uhungarumlaut] >>";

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

        drawFilledRect(sb, CARD_X, 62, CARD_W, 748, 0.96, 0.98, 1.00);
        drawStrokedRect(sb, CARD_X, 62, CARD_W, 748, 1.5, 0.12, 0.58, 0.74);

        drawFilledRect(sb, CARD_X, 730, CARD_W, 80, 0.05, 0.10, 0.22);
        drawFilledRect(sb, 397, 730, 164, 80, 0.13, 0.16, 0.31);
        drawFilledRect(sb, CARD_X, 726, CARD_W, 4, 0.08, 0.72, 0.86);

        drawText(sb, "F2", 17, 52, 778, 1.0, 1.0, 1.0, "CSILLAGKÖZ LÉGITÁRSASÁG");
        drawText(sb, "F1", 9, 52, 758, 0.62, 0.90, 0.96, "INTERGALAKTIKUS BESZÁLLÓKÁRTYA  •  BOARDING PASS");
        drawText(sb, "F2", 9, 412, 778, 0.96, 0.78, 0.20, "JEGYAZONOSÍTÓ");
        drawText(sb, "F2", 11, 412, 758, 1.0, 1.0, 1.0, safe(ticket.getTicketId(), "TKT-000000"));

        Flight flight = ticket.getFlight();
        String fallbackDeparture = firstNonBlank(
                departureOverride,
                extra != null ? extra.departure : null,
                model != null ? model.getDeparture() : null
        );
        String departure = safe(fallbackDeparture, "Föld (Terra Központ)");

        String fallbackDest = firstNonBlank(
                (flight != null && flight.getDestination() != null) ? flight.getDestination().getName() : null,
                model != null ? model.getDestination() : null
        );
        String destination = safe(fallbackDest, "Ismeretlen cél");

        String flightId = (flight != null) ? safe(flight.getFlightId(), "CSK-001") : "CSK-001";
        String depTime = (flight != null && flight.getDepartureTime() != null)
                ? formatDateTime(flight.getDepartureTime())
                : formatDateTime(ticket.getBookingDate());
        String status = (flight != null) ? safe(flight.getStatus(), "MEGERŐSÍTVE") : "MEGERŐSÍTVE";

        drawFilledRect(sb, 50, 628, 495, 86, 1.0, 1.0, 1.0);
        drawStrokedRect(sb, 50, 628, 495, 86, 1.0, 0.78, 0.86, 0.93);

        drawText(sb, "F2", 8, 64, 698, 0.40, 0.48, 0.58, "INDULÁSI ÁLLOMÁS");
        drawWrappedText(sb, "F2", 11, 13.0, 64, 679, 186, 2, 0.05, 0.10, 0.22, departure);
        drawText(sb, "F1", 9, 64, 638, 0.35, 0.43, 0.53, "Indulás: " + depTime);

        drawText(sb, "F2", 14, 274, 674, 0.08, 0.65, 0.80, "===>");
        drawText(sb, "F2", 9, 268, 650, 0.38, 0.46, 0.56, flightId);

        drawText(sb, "F2", 8, 348, 698, 0.40, 0.48, 0.58, "CÉLÁLLOMÁS");
        drawWrappedText(sb, "F2", 11, 13.0, 348, 679, 187, 2, 0.05, 0.10, 0.22, destination);

        Passenger passenger = ticket.getPassenger();
        String pName = (passenger != null) ? safe(passenger.getName(), "-") : "-";
        String pId = (passenger != null) ? safe(passenger.getGalacticId(), "-") : "-";
        int ageVal = (passenger != null) ? passenger.getAge() : 0;
        String ageText = ageVal > 0
                ? (ageVal + " év" + (ageVal < 18 ? " (Kiskorú)" : ""))
                : "-";
        String cabinText = formatTravelClass(ticket.getTravelClass());
        String seatText = safe(ticket.getSeatNumber(), "N/A");
        String priceText = String.format(Locale.US, "%.0f Ft", ticket.getFinalPrice());

        drawBox(sb, 50, 550, 158, 64, "UTAS NEVE", pName);
        drawBox(sb, 218, 550, 159, 64, "OKMÁNYSZÁM / ID", pId);
        drawBox(sb, 387, 550, 158, 64, "ÉLETKOR", ageText);

        drawBox(sb, 50, 476, 158, 64, "KABINOSZTÁLY", cabinText);
        drawBox(sb, 218, 476, 159, 64, "ÜLŐHELY", seatText);
        drawBox(sb, 387, 476, 158, 64, "FIZETETT ÖSSZEG", priceText);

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

        drawBox(sb, 50, 408, 185, 56, "E-MAIL CÍM", email);
        drawBox(sb, 245, 408, 150, 56, "TELEFONSZÁM", phone);
        drawBox(sb, 405, 408, 140, 56, "UTASTÍPUS", pType);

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
                ? "SZEMÉLYI IG. SZÁM"
                : "OKMÁNYSZÁM";

        boolean showGuardian = (passenger != null && passenger.isMinor())
                || (gName != null && !gName.isBlank());

        if (showGuardian) {
            drawFilledRect(sb, 50, 274, 495, 122, 1.0, 0.98, 0.91);
            drawStrokedRect(sb, 50, 274, 495, 122, 1.2, 0.86, 0.66, 0.14);

            drawText(sb, "F2", 9, 64, 378, 0.62, 0.40, 0.0,
                    "TÖRVÉNYES KÉPVISELŐ ADATAI (18 ÉV ALATTI UTAS)");

            drawText(sb, "F2", 8, 64, 356, 0.42, 0.46, 0.52, "KÉPVISELŐ NEVE:");
            drawFitted(sb, 64, 341, 221, safe(gName, "-"), 2);

            drawText(sb, "F2", 8, 305, 356, 0.42, 0.46, 0.52, gDocType + ":");
            drawFitted(sb, 305, 341, 221, safe(gDoc, "-"), 2);

            drawText(sb, "F2", 8, 64, 311, 0.42, 0.46, 0.52, "TELEFONSZÁM:");
            drawFitted(sb, 64, 296, 221, safe(gPhone, "-"), 2);

            drawText(sb, "F2", 8, 305, 311, 0.42, 0.46, 0.52, "E-MAIL CÍM:");
            drawFitted(sb, 305, 296, 221, safe(gEmail, "-"), 2);
        }

        drawDashedLine(sb, CARD_X, 238, CARD_X + CARD_W, 238);

        drawCenteredBarcode(sb, ticket, flightId, seatText, CARD_CENTER_X, 150, 50);

        drawCenteredText(sb, "F2", 10, CARD_CENTER_X, 128, 0.05, 0.10, 0.22,
                safe(ticket.getTicketId(), "TKT-000000") + "   •   Kiállítva: " + formatDateTime(ticket.getBookingDate()));
        drawCenteredText(sb, "F1", 8, CARD_CENTER_X, 98, 0.38, 0.46, 0.56,
                "Érkezés a csillagkapuhoz legkésőbb indulás előtt 60 perccel. Biztonságos utazást kívánunk!");

        byte[] pdfBytes = buildSinglePagePdf(sb.toString());
        try (FileOutputStream fos = new FileOutputStream(outputFile)) {
            fos.write(pdfBytes);
        }

        return outputFile;
    }

    private void drawCenteredBarcode(StringBuilder sb, Ticket ticket, String flightId, String seatText,
                                     double centerX, double y, double height) {
        String codeBasis = safe(ticket.getTicketId(), "CSK-BOARDING") + "-" + flightId + "-" + seatText;
        final int barCount = 68;
        final double gap = 2.2;

        double[] widths = new double[barCount];
        double totalWidth = 0.0;
        for (int i = 0; i < barCount; i++) {
            int ch = codeBasis.charAt(i % codeBasis.length());
            double barW = ((ch + i * 3) % 3 == 0) ? 3.2 : 1.6;
            widths[i] = barW;
            totalWidth += barW;
            if (i < barCount - 1) {
                totalWidth += gap;
            }
        }

        double currentX = centerX - (totalWidth / 2.0);
        for (int i = 0; i < barCount; i++) {
            double barW = widths[i];
            if (i % 2 == 0) {
                drawFilledRect(sb, currentX, y, barW, height, 0.05, 0.10, 0.22);
            } else {
                drawFilledRect(sb, currentX, y, barW, height, 0.08, 0.65, 0.80);
            }
            currentX += barW + gap;
        }
    }

    private void drawWrappedText(StringBuilder sb, String fontKey, int fontSize, double lineHeight,
                                 double x, double firstLineY, double maxWidth, int maxLines,
                                 double r, double g, double b, String rawText) {
        List<String> lines = wrapText(rawText, fontSize, maxWidth, maxLines);
        for (int i = 0; i < lines.size(); i++) {
            double lineY = firstLineY - (i * lineHeight);
            drawText(sb, fontKey, fontSize, x, lineY, r, g, b, lines.get(i));
        }
    }

    private List<String> wrapText(String text, int fontSize, double maxWidth, int maxLines) {
        List<String> result = new ArrayList<>();
        String cleaned = safe(text, "-");
        int maxCharsPerLine = Math.max(8, (int) Math.floor(maxWidth / (fontSize * 0.52)));

        String[] words = cleaned.split("\\s+");
        StringBuilder currentLine = new StringBuilder();

        for (String word : words) {
            if (word.length() > maxCharsPerLine) {
                if (currentLine.length() > 0) {
                    result.add(currentLine.toString());
                    currentLine.setLength(0);
                    if (result.size() >= maxLines) {
                        break;
                    }
                }
                int idx = 0;
                while (idx < word.length() && result.size() < maxLines) {
                    int end = Math.min(word.length(), idx + maxCharsPerLine);
                    String chunk = word.substring(idx, end);
                    if (result.size() == maxLines - 1 && end < word.length()) {
                        chunk = truncate(chunk, maxCharsPerLine);
                    }
                    result.add(chunk);
                    idx = end;
                }
                if (result.size() >= maxLines) {
                    break;
                }
                continue;
            }

            String candidate = (currentLine.length() == 0) ? word : (currentLine + " " + word);
            if (candidate.length() <= maxCharsPerLine) {
                currentLine.setLength(0);
                currentLine.append(candidate);
            } else {
                result.add(currentLine.toString());
                if (result.size() >= maxLines) {
                    currentLine.setLength(0);
                    break;
                }
                currentLine.setLength(0);
                currentLine.append(word);
            }
        }

        if (currentLine.length() > 0 && result.size() < maxLines) {
            result.add(currentLine.toString());
        }

        if (result.size() == maxLines && cleaned.length() > result.stream().mapToInt(String::length).sum() + maxLines) {
            int lastIdx = result.size() - 1;
            result.set(lastIdx, truncate(result.get(lastIdx), maxCharsPerLine));
        }

        return result;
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
        drawFitted(sb, x + 9, y + h - 32, w - 18, value, 3);
    }

    private void drawFitted(StringBuilder sb, double x, double y, double width, String value, int maxLines) {
        int size = 10;
        List<String> lines = splitToWidth(value, width, size);
        while (lines.size() > maxLines && size > 1) {
            lines = splitToWidth(value, width, --size);
        }
        for (int i = 0; i < lines.size(); i++) {
            drawText(sb, "F2", size, x, y - i * (size + 1), 0.05, 0.10, 0.22, lines.get(i));
        }
    }

    private List<String> splitToWidth(String value, double width, int size) {
        List<String> lines = new ArrayList<>();
        String text = safe(value, "-");
        int start = 0;
        while (start < text.length()) {
            int end = start;
            int space = -1;
            double used = 0;
            while (end < text.length()) {
                char ch = text.charAt(end);
                double units = " ilI.,:;!'|".indexOf(ch) >= 0 ? .31
                        : "MWmŵw@%".indexOf(ch) >= 0 ? .92 : Character.isUpperCase(ch) ? .72 : .61;
                if (used + units * size > width) break;
                used += units * size;
                if (ch == ' ') space = end;
                end++;
            }
            if (end < text.length() && space > start) end = space;
            lines.add(text.substring(start, end));
            start = end;
            while (start < text.length() && text.charAt(start) == ' ') start++;
        }
        return lines;
    }

    private String formatTravelClass(String travelClass) {
        if (travelClass == null) {
            return "ECONOMY";
        }
        switch (travelClass.toUpperCase(Locale.ROOT)) {
            case "FIRST_CLASS":
                return "FIRST CLASS (Első)";
            case "BUSINESS":
                return "BUSINESS (Másod)";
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

    private void drawCenteredText(StringBuilder sb, String fontKey, int fontSize, double centerX, double y,
                                  double r, double g, double b, String rawText) {
        String encoded = encodePdfText(rawText);
        double approxWidth = estimateWinAnsiTextWidth(rawText, fontSize);
        double startX = centerX - (approxWidth / 2.0);
        sb.append(String.format(Locale.US, "BT /%s %d Tf %.3f %.3f %.3f rg %.2f %.2f Td (%s) Tj ET\n",
                fontKey, fontSize, r, g, b, startX, y, encoded));
    }

    private double estimateWinAnsiTextWidth(String text, int fontSize) {
        if (text == null || text.isEmpty()) {
            return 0.0;
        }
        return text.length() * (fontSize * 0.47);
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
        if (maxLen <= 1) {
            return ".";
        }
        return text.substring(0, maxLen - 1) + ".";
    }

    private String safe(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }

    private String formatDateTime(LocalDateTime dt) {
        return dt != null ? dt.format(DATE_TIME_FMT) : "-";
    }

    // Ékezetes és speciális karakterek kódolása WinAnsi (CP1252) oktális formára
    private String encodePdfText(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' || c == '(' || c == ')') {
                out.append('\\').append(c);
            } else if (c >= 32 && c <= 126) {
                out.append(c);
            } else {
                int cp1252 = toCp1252Code(c);
                if (cp1252 >= 0) {
                    out.append(String.format(Locale.US, "\\%03o", cp1252));
                } else {
                    out.append('?');
                }
            }
        }
        return out.toString();
    }

    private int toCp1252Code(char c) {
        switch (c) {
            case 'Á': return 0xC1;
            case 'É': return 0xC9;
            case 'Í': return 0xCD;
            case 'Ó': return 0xD3;
            case 'Ö': return 0xD6;
            case 'Ő': return 129;
            case 'Ú': return 0xDA;
            case 'Ü': return 0xDC;
            case 'Ű': return 141;
            case 'á': return 0xE1;
            case 'é': return 0xE9;
            case 'í': return 0xED;
            case 'ó': return 0xF3;
            case 'ö': return 0xF6;
            case 'ő': return 143;
            case 'ú': return 0xFA;
            case 'ü': return 0xFC;
            case 'ű': return 144;
            case '•': return 0x95;
            default:
                return (c <= 0xFF) ? (int) c : -1;
        }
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
        writeAscii(pdf, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding "
                + HUNGARIAN_ENCODING + " >>\nendobj\n");

        offsets.add(pdf.size());
        writeAscii(pdf, "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding "
                + HUNGARIAN_ENCODING + " >>\nendobj\n");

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
