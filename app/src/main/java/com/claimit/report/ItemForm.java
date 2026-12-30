package com.claimit.report;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** Fields shared by the "I lost" and "I found" forms. */
public abstract class ItemForm {

    private static final String PIN_MESSAGE = "Please mark a place in India on the map";

    @NotNull(message = "Please choose what it is")
    private Category category;

    @NotNull(message = "Please choose a colour")
    private Colour colour;

    @Size(max = 60, message = "Brand is too long")
    private String brand;

    @Size(max = 80, message = "Name is too long")
    private String nameOnItem;

    @NotBlank(message = "Please describe the item")
    @Size(max = 600, message = "Please keep the description under 600 characters")
    private String description;

    @NotNull(message = "Please choose a date")
    @PastOrPresent(message = "The date cannot be in the future")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate itemDate;

    @NotBlank(message = "Please name the area")
    @Size(max = 120, message = "Area name is too long")
    private String areaName;

    // The limits are a rough box around India, since the first version is for India only.
    @NotNull(message = PIN_MESSAGE)
    @DecimalMin(value = "6.0", message = PIN_MESSAGE)
    @DecimalMax(value = "38.0", message = PIN_MESSAGE)
    private Double latitude;

    @NotNull(message = PIN_MESSAGE)
    @DecimalMin(value = "68.0", message = PIN_MESSAGE)
    @DecimalMax(value = "98.0", message = PIN_MESSAGE)
    private Double longitude;

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public Colour getColour() {
        return colour;
    }

    public void setColour(Colour colour) {
        this.colour = colour;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getNameOnItem() {
        return nameOnItem;
    }

    public void setNameOnItem(String nameOnItem) {
        this.nameOnItem = nameOnItem;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getItemDate() {
        return itemDate;
    }

    public void setItemDate(LocalDate itemDate) {
        this.itemDate = itemDate;
    }

    public String getAreaName() {
        return areaName;
    }

    public void setAreaName(String areaName) {
        this.areaName = areaName;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }
}
