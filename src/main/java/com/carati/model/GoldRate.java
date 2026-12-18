package com.carati.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Today's gold price per gram for one karat. Every piece's price is calculated from it,
 * so when the rate changes, every piece of that karat changes price.
 */
@Entity
@Table(name = "gold_rates")
public class GoldRate {

    /** The karats the shop sells, as in the Node.js version. */
    public static final int[] SUPPORTED_KARATS = {9, 14, 18, 21, 22, 24};

    @Id
    private Integer karat;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal ratePerGram;

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    private String updatedBy;

    protected GoldRate() {
    }

    public GoldRate(Integer karat, BigDecimal ratePerGram) {
        this.karat = karat;
        this.ratePerGram = ratePerGram;
    }

    public static boolean isSupported(Integer karat) {
        if (karat == null) return false;
        for (int k : SUPPORTED_KARATS) if (k == karat) return true;
        return false;
    }

    public Integer getKarat() { return karat; }
    public BigDecimal getRatePerGram() { return ratePerGram; }
    public void setRatePerGram(BigDecimal ratePerGram) { this.ratePerGram = ratePerGram; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
}
