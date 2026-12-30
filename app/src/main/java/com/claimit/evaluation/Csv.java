package com.claimit.evaluation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A small CSV reader and writer. Handles quotes and commas, one record per line. */
final class Csv {

    private Csv() {
    }

    /** Each row becomes a map from column name to value. */
    static List<Map<String, String>> read(List<String> lines) {
        List<Map<String, String>> rows = new ArrayList<>();
        List<String> header = null;
        for (int number = 0; number < lines.size(); number++) {
            String line = lines.get(number).replace("\uFEFF", "");
            if (line.isBlank()) {
                continue;
            }
            List<String> values = split(line);
            if (header == null) {
                header = values;
                continue;
            }
            if (values.size() != header.size()) {
                throw new IllegalArgumentException("Line " + (number + 1) + " has " + values.size()
                        + " columns but the first line has " + header.size());
            }
            Map<String, String> row = new LinkedHashMap<>();
            for (int i = 0; i < header.size(); i++) {
                row.put(header.get(i).trim(), values.get(i).trim());
            }
            rows.add(row);
        }
        return rows;
    }

    private static List<String> split(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"' && quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                value.append('"');
                i++;
            } else if (c == '"') {
                quoted = !quoted;
            } else if (c == ',' && !quoted) {
                values.add(value.toString());
                value.setLength(0);
            } else {
                value.append(c);
            }
        }
        values.add(value.toString());
        return values;
    }

    static String line(Object... values) {
        List<String> cells = new ArrayList<>();
        for (Object value : values) {
            cells.add('"' + String.valueOf(value).replace("\"", "\"\"") + '"');
        }
        return String.join(",", cells);
    }
}
