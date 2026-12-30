package com.claimit.claim;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ClaimForm {

    @NotBlank(message = "Please answer this question")
    @Size(max = 200, message = "Please keep the answer under 200 characters")
    private String answer1;

    @Size(max = 200, message = "Please keep the answer under 200 characters")
    private String answer2;

    public String getAnswer1() {
        return answer1;
    }

    public void setAnswer1(String answer1) {
        this.answer1 = answer1;
    }

    public String getAnswer2() {
        return answer2;
    }

    public void setAnswer2(String answer2) {
        this.answer2 = answer2;
    }
}
