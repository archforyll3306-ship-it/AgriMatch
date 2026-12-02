package com.mycompany.agrimatch.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Writes a table to a CSV file that opens correctly in Excel:
 * UTF-8 with a byte-order mark (so names like "Peña" survive), Windows line endings, quoted where needed.
 * Numbers are written as plain numbers (no "P", no "kg", no thousands commas) so Excel can add them up.
 * Text that starts with = + - or @ gets a leading apostrophe, because Excel would run it as a formula.
 */
final class Csv {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String NEWLINE = "\r\n";

    private Csv() {}

    /** Each row holds String, Number, BigDecimal, LocalDate, LocalDateTime or null, one value per header. */
    static void write(Path file, String[] header, List<Object[]> rows) throws IOException {
        StringBuilder sb = new StringBuilder("\uFEFF");
        for (int i = 0; i < header.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(quote(header[i]));
        }
        sb.append(NEWLINE);
        for (Object[] row : rows) {
            for (int i = 0; i < row.length; i++) {
                if (i > 0) sb.append(',');
                sb.append(cell(row[i]));
            }
            sb.append(NEWLINE);
        }
        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
    }

    static String cell(Object v) {
        if (v == null) return "";
        if (v instanceof BigDecimal d) return d.setScale(2, RoundingMode.HALF_UP).toPlainString();
        if (v instanceof Number n) return n.toString();
        if (v instanceof LocalDateTime t) return t.format(DATE_TIME);
        if (v instanceof LocalDate d) return d.toString();

        String s = v.toString();
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) s = "'" + s;   // stop Excel treating it as a formula
        return quote(s);
    }

    private static String quote(String s) {
        boolean needs = s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r");
        return needs ? "\"" + s.replace("\"", "\"\"") + "\"" : s;
    }
}