package com.claimit.place;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Reads the tab-separated file made by local/fetch-safe-places.sh. */
final class SafePlaceFile {

    private static final Map<String, String> TYPES = Map.of(
            "police", "Police station",
            "post_office", "Post office",
            "fuel", "Petrol pump",
            "bus_station", "Bus station",
            "college", "College",
            "university", "University");
    private static final int MAX_NAME = 120;

    record Row(String name, String type, double latitude, double longitude) {
    }

    private SafePlaceFile() {
    }

    /** Columns: amenity, name, latitude, longitude. Rows that cannot be used are skipped. */
    static List<Row> read(List<String> lines) {
        List<Row> rows = new ArrayList<>();
        for (String line : lines) {
            String[] parts = line.split("\t", -1);
            if (parts.length != 4 || !TYPES.containsKey(parts[0].trim())) {
                continue;
            }
            String type = TYPES.get(parts[0].trim());
            String name = parts[1].isBlank() ? type : parts[1].trim();
            try {
                rows.add(new Row(name.length() > MAX_NAME ? name.substring(0, MAX_NAME) : name, type,
                        Double.parseDouble(parts[2].trim()), Double.parseDouble(parts[3].trim())));
            } catch (NumberFormatException e) {
                // a row without a proper position is of no use on a map
            }
        }
        return rows;
    }
}
