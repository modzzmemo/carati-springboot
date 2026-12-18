package com.carati.model;

/**
 * The life of a reservation:
 *   PENDING   - the shopper reserved; the pieces are held for 30 minutes
 *   CONFIRMED - staff confirmed the payment; the pieces are sold
 *   CANCELLED - staff cancelled it; the pieces are available again
 *   EXPIRED   - nobody confirmed it in time; the background job released the pieces
 */
public enum OrderStatus {
    PENDING,
    CONFIRMED,
    CANCELLED,
    EXPIRED
}
