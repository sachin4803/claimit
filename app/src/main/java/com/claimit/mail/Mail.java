package com.claimit.mail;

/** An email to send once the current change has been saved. */
public record Mail(String to, String subject, String text) {
}
