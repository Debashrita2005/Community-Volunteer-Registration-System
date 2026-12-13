package com.bcet.club.util;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/**
 * Generates Excel-compatible UTF-8 with BOM CSV exports using Apache Commons CSV,
 * protecting all cells against CSV formula injection (=, +, -, @).
 */
@Component
public class CsvExportHelper {

    private static final byte[] UTF8_BOM = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    public byte[] writeCsvWithBom(String[] headers, List<List<Object>> rows) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            out.write(UTF8_BOM);
            try (OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
                 CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder().setHeader(headers).build())) {
                for (List<Object> row : rows) {
                    Object[] sanitized = row.stream()
                            .map(this::sanitizeCell)
                            .toArray();
                    printer.printRecord(sanitized);
                }
                printer.flush();
            }
            return out.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to generate CSV export.", ex);
        }
    }

    public String sanitizeCell(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        if (text.isEmpty()) {
            return "";
        }
        char first = text.charAt(0);
        if (first == '=' || first == '+' || first == '-' || first == '@') {
            return "'" + text;
        }
        return text;
    }

    public String buildRegistrationsFilename(String clubName, String eventName) {
        String safeClub = sanitizeFilenamePart(clubName);
        String safeEvent = sanitizeFilenamePart(eventName);
        return safeClub + "_" + safeEvent + "_registrations_" + LocalDate.now() + ".csv";
    }

    public String buildAllRegistrationsFilename() {
        return "All_Events_registrations_" + LocalDate.now() + ".csv";
    }

    private String sanitizeFilenamePart(String input) {
        if (input == null || input.isBlank()) {
            return "Event";
        }
        String cleaned = input.trim().replaceAll("[^a-zA-Z0-9]+", "_");
        cleaned = cleaned.replaceAll("^_+|_+$", "");
        if (cleaned.length() > 40) {
            cleaned = cleaned.substring(0, 40);
        }
        return cleaned.isEmpty() ? "Event" : cleaned;
    }
}
