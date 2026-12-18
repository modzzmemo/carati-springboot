package com.carati.service;

/** Published when someone sends a message from the Contact page. */
public record ContactMessageEvent(String name, String email, String subject, String message) {
}
