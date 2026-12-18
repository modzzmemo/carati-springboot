package com.carati.service;

/**
 * A business rule said no: "this piece was just reserved", "the basket is empty", ...
 * Controllers catch it and show the message to the user. When it is about one form field,
 * field names it so the page can show the message next to that field.
 */
public class ShopException extends RuntimeException {

    private final String field;

    public ShopException(String message) {
        this(null, message);
    }

    public ShopException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
