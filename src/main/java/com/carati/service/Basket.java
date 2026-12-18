package com.carati.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The shopper's basket. @SessionScope means Spring makes one Basket per browser session,
 * so every visitor has their own. It holds only piece ids; prices are always worked out fresh.
 */
@Component
@SessionScope
public class Basket implements Serializable {

    private final Set<Long> pieceIds = new LinkedHashSet<>();
    private final int limit;

    public Basket(@Value("${carati.basket-limit}") int limit) {
        this.limit = limit;
    }

    public void add(Long pieceId) {
        if (pieceIds.contains(pieceId)) return;
        if (pieceIds.size() >= limit) {
            throw new ShopException("A reservation can hold at most " + limit + " pieces");
        }
        pieceIds.add(pieceId);
    }

    public void remove(Long pieceId) {
        pieceIds.remove(pieceId);
    }

    public void clear() {
        pieceIds.clear();
    }

    public boolean contains(Long pieceId) {
        return pieceIds.contains(pieceId);
    }

    public List<Long> getPieceIds() {
        return new ArrayList<>(pieceIds);
    }

    public int getSize() {
        return pieceIds.size();
    }

    public int getLimit() {
        return limit;
    }
}
