package com.carati.service;

import com.carati.model.Piece;

import java.math.BigDecimal;

/** A piece together with its price today. Pages and the REST API show these. */
public record PricedPiece(Piece piece, BigDecimal price) {
}
