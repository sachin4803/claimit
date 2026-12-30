package com.claimit.user;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegisterForm {

    /** Empty, or a 10-digit Indian mobile number. */
    public static final String PHONE = "^$|^[6-9][0-9]{9}$";

    @NotBlank(message = "Please enter your name")
    @Size(max = 80, message = "Name is too long")
    private String name;

    @NotBlank(message = "Please enter your email")
    @Email(message = "This does not look like an email address")
    @Size(max = 190, message = "Email is too long")
    private String email;

    @Pattern(regexp = PHONE, message = "Enter a 10-digit Indian mobile number, or leave it empty")
    private String phone;

    @NotNull(message = "Please choose a password")
    @Size(min = 8, max = 64, message = "Use 8 to 64 characters")
    private String password;

    @AssertTrue(message = "Please agree before creating an account")
    private boolean consent;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public boolean isConsent() {
        return consent;
    }

    public void setConsent(boolean consent) {
        this.consent = consent;
    }
}
