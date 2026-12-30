package com.claimit.report;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class LostForm extends ItemForm {

    @NotNull(message = "Please choose a search distance")
    @Min(value = 1, message = "Choose at least 1 km")
    @Max(value = 100, message = "Choose 100 km or less")
    private Integer searchDistanceKm = 5;

    public Integer getSearchDistanceKm() {
        return searchDistanceKm;
    }

    public void setSearchDistanceKm(Integer searchDistanceKm) {
        this.searchDistanceKm = searchDistanceKm;
    }
}
