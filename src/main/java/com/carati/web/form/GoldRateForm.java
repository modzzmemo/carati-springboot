package com.carati.web.form;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class GoldRateForm {

    /** A rate of zero would price every piece at its making charge and stones alone. */
    @NotNull(message = "Enter the rate per gram")
    @DecimalMin(value = "0", inclusive = false, message = "The rate must be more than 0")
    @DecimalMax(value = "1000000", message = "The rate is too large")
    @Digits(integer = 7, fraction = 2, message = "Use at most 2 decimals")
    private BigDecimal ratePerGram;

    /** Ticked to confirm a change bigger than carati.gold-rate-confirm-percent. */
    private boolean confirm;

    public BigDecimal getRatePerGram() { return ratePerGram; }
    public void setRatePerGram(BigDecimal ratePerGram) { this.ratePerGram = ratePerGram; }
    public boolean isConfirm() { return confirm; }
    public void setConfirm(boolean confirm) { this.confirm = confirm; }
}
