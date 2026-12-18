package com.carati.service;

import com.carati.model.GoldRate;
import com.carati.repository.GoldRateRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Staff: set today's gold rate. As in the Node.js version, a big change (more than
 * carati.gold-rate-confirm-percent) must be confirmed, so a typo like 58000 instead of 5800
 * cannot re-price the whole shop by accident.
 */
@Service
public class GoldRateService {

    private final GoldRateRepository goldRateRepository;
    private final BigDecimal confirmPercent;

    public GoldRateService(GoldRateRepository goldRateRepository,
                           @Value("${carati.gold-rate-confirm-percent}") BigDecimal confirmPercent) {
        this.goldRateRepository = goldRateRepository;
        this.confirmPercent = confirmPercent;
    }

    @Transactional(readOnly = true)
    public List<GoldRate> list() {
        return goldRateRepository.findAllByOrderByKaratAsc();
    }

    @Transactional
    public GoldRate update(Integer karat, BigDecimal newRate, boolean confirmed, String staffEmail) {
        if (!GoldRate.isSupported(karat)) {
            throw new ShopException("Karat must be 9, 14, 18, 21, 22 or 24");
        }
        // Lock the row: two staff changing the same rate are judged one after the other.
        GoldRate rate = goldRateRepository.findForUpdate(karat).orElse(null);
        if (rate == null) {
            rate = new GoldRate(karat, newRate);
        } else {
            BigDecimal change = changePercent(rate.getRatePerGram(), newRate);
            if (change.compareTo(confirmPercent) > 0 && !confirmed) {
                throw new ShopException("ratePerGram", "This changes the " + karat + "K rate by "
                        + change.setScale(2, RoundingMode.HALF_UP) + "%. Tick \"Confirm\" and save again if it is right.");
            }
            rate.setRatePerGram(newRate);
        }
        rate.setUpdatedAt(LocalDateTime.now());
        rate.setUpdatedBy(staffEmail);
        return goldRateRepository.save(rate);
    }

    static BigDecimal changePercent(BigDecimal from, BigDecimal to) {
        return to.subtract(from).abs().multiply(BigDecimal.valueOf(100)).divide(from, 6, RoundingMode.HALF_UP);
    }
}
