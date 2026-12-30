package com.claimit.report;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class FoundForm extends ItemForm {

    @NotNull(message = "Please tell us where the item is now")
    private ReturnWay returnWay;

    @Size(max = 200, message = "Please keep this under 200 characters")
    private String placeNote;

    @NotBlank(message = "Please write one question that only the owner can answer")
    @Size(max = 150, message = "Please keep the question under 150 characters")
    private String question1;

    @Size(max = 150, message = "Please keep the question under 150 characters")
    private String question2;

    public ReturnWay getReturnWay() {
        return returnWay;
    }

    public void setReturnWay(ReturnWay returnWay) {
        this.returnWay = returnWay;
    }

    public String getPlaceNote() {
        return placeNote;
    }

    public void setPlaceNote(String placeNote) {
        this.placeNote = placeNote;
    }

    public String getQuestion1() {
        return question1;
    }

    public void setQuestion1(String question1) {
        this.question1 = question1;
    }

    public String getQuestion2() {
        return question2;
    }

    public void setQuestion2(String question2) {
        this.question2 = question2;
    }
}
