package com.claimit.place;

import com.claimit.match.MatchFilter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/** Police stations, post offices and other places near a pin. Taken from OpenStreetMap once and stored. */
@Service
public class SafePlaceService {

    private static final Logger log = LoggerFactory.getLogger(SafePlaceService.class);
    private static final double ABOUT_FIVE_KM = 0.05;
    private static final int SHOW = 8;

    public record Nearby(String name, String type, double latitude, double longitude, double km) {
    }

    private final SafePlaceRepository places;
    private final Path file;

    public SafePlaceService(SafePlaceRepository places, @Value("${claimit.safe-places-file}") String file) {
        this.places = places;
        this.file = Path.of(file);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void loadOnce() {
        if (!Files.exists(file) || places.count() > 0) {
            return;
        }
        try {
            List<SafePlace> loaded = SafePlaceFile.read(Files.readAllLines(file)).stream().map(SafePlace::new).toList();
            places.saveAll(loaded);
            log.info("Loaded {} safe places", loaded.size());
        } catch (IOException e) {
            log.warn("Could not read safe places from {}", file, e);
        }
    }

    public List<Nearby> near(double latitude, double longitude) {
        return places.findInside(latitude - ABOUT_FIVE_KM, latitude + ABOUT_FIVE_KM,
                        longitude - ABOUT_FIVE_KM, longitude + ABOUT_FIVE_KM).stream()
                .map(place -> new Nearby(place.getName(), place.getType(), place.getLatitude(), place.getLongitude(),
                        MatchFilter.distanceKm(latitude, longitude, place.getLatitude(), place.getLongitude())))
                .sorted(Comparator.comparingDouble(Nearby::km))
                .limit(SHOW)
                .toList();
    }
}
