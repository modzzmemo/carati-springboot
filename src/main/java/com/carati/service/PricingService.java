package com.carati.service;

import com.carati.model.GoldRate;
import com.carati.model.Piece;
import com.carati.repository.GoldRateRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The price formula, the same as the Node.js version (pricing.service.ts):
 *
 *     price = (gold rate per gram + making charge per gram) x weight in grams + stone value
 *
 * rounded half-up to 2 decimals. BigDecimal is used for money because double cannot store
 * values like 0.1 exactly.
 */
@Service
public class PricingService {

    private final GoldRateRepository goldRateRepository;

    public PricingService(GoldRateRepository goldRateRepository) {
        this.goldRateRepository = goldRateRepository;
    }

    public static BigDecimal calculate(BigDecimal goldRate, BigDecimal makingChargePerGram,
                                       BigDecimal weightGrams, BigDecimal stoneValue) {
        return goldRate.add(makingChargePerGram)
                .multiply(weightGrams)
                .add(stoneValue)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Today's rates, karat -> rate per gram. */
    public Map<Integer, BigDecimal> currentRates() {
        Map<Integer, BigDecimal> rates = new LinkedHashMap<>();
        for (GoldRate rate : goldRateRepository.findAllByOrderByKaratAsc()) {
            rates.put(rate.getKarat(), rate.getRatePerGram());
        }
        return rates;
    }

    public BigDecimal priceOf(Piece piece, Map<Integer, BigDecimal> rates) {
        BigDecimal rate = rates.get(piece.getKarat());
        if (rate == null) {
            throw new ShopException("There is no gold rate for " + piece.getKarat() + "K");
        }
        return calculate(rate, piece.getMakingChargePerGram(), piece.getWeightGrams(), piece.getStoneValue());
    }
}
