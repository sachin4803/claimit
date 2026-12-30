package com.claimit.web;

import com.claimit.place.SafePlaceService;
import com.claimit.place.SafePlaceService.Nearby;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SafePlaceController {

    private final SafePlaceService places;

    public SafePlaceController(SafePlaceService places) {
        this.places = places;
    }

    @GetMapping("/safe-places")
    public List<Nearby> near(@RequestParam(name = "latitude") double latitude,
                             @RequestParam(name = "longitude") double longitude) {
        return places.near(latitude, longitude);
    }
}
