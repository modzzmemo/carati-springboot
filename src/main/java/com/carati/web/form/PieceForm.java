package com.carati.web.form;

import com.carati.model.Piece;
import com.carati.model.Publication;
import com.carati.validation.SupportedKarat;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** The admin form to add or edit a piece. The limits are the same as the Node.js version. */
public class PieceForm {

    @NotBlank(message = "Serial number is required")
    @Size(max = 40, message = "Serial number is too long")
    @Pattern(regexp = "^[A-Za-z0-9-]+$", message = "Use only letters, numbers and dashes")
    private String serialNumber;

    @NotBlank(message = "Title is required")
    @Size(max = 120, message = "Title is too long")
    private String title;

    @NotNull(message = "Choose a category")
    private Long categoryId;

    @NotNull(message = "Choose a karat")
    @SupportedKarat
    private Integer karat;

    @NotNull(message = "Weight is required")
    @DecimalMin(value = "0", inclusive = false, message = "Weight must be more than 0")
    @DecimalMax(value = "10000", message = "Weight can be at most 10,000 g")
    @Digits(integer = 5, fraction = 3, message = "Weight can have at most 3 decimals")
    private BigDecimal weightGrams;

    @NotNull(message = "Making charge is required")
    @DecimalMin(value = "0", message = "Making charge cannot be negative")
    @DecimalMax(value = "1000000", message = "Making charge is too large")
    @Digits(integer = 7, fraction = 2, message = "Use at most 2 decimals")
    private BigDecimal makingChargePerGram;

    @NotNull(message = "Stone value is required (0 if none)")
    @DecimalMin(value = "0", message = "Stone value cannot be negative")
    @DecimalMax(value = "100000000", message = "Stone value is too large")
    @Digits(integer = 9, fraction = 2, message = "Use at most 2 decimals")
    private BigDecimal stoneValue = BigDecimal.ZERO;

    @Size(max = 2000, message = "Description can be at most 2000 characters")
    private String description;

    @Size(max = 300, message = "Image URL is too long")
    private String imageUrl;

    @NotNull(message = "Choose whether the shop shows it")
    private Publication publication = Publication.PUBLISHED;

    public static PieceForm from(Piece piece) {
        PieceForm f = new PieceForm();
        f.serialNumber = piece.getSerialNumber();
        f.title = piece.getTitle();
        f.categoryId = piece.getCategory().getId();
        f.karat = piece.getKarat();
        f.weightGrams = piece.getWeightGrams();
        f.makingChargePerGram = piece.getMakingChargePerGram();
        f.stoneValue = piece.getStoneValue();
        f.description = piece.getDescription();
        f.imageUrl = piece.getImageUrl();
        f.publication = piece.getPublication();
        return f;
    }

    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public Integer getKarat() { return karat; }
    public void setKarat(Integer karat) { this.karat = karat; }
    public BigDecimal getWeightGrams() { return weightGrams; }
    public void setWeightGrams(BigDecimal weightGrams) { this.weightGrams = weightGrams; }
    public BigDecimal getMakingChargePerGram() { return makingChargePerGram; }
    public void setMakingChargePerGram(BigDecimal makingChargePerGram) { this.makingChargePerGram = makingChargePerGram; }
    public BigDecimal getStoneValue() { return stoneValue; }
    public void setStoneValue(BigDecimal stoneValue) { this.stoneValue = stoneValue; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public Publication getPublication() { return publication; }
    public void setPublication(Publication publication) { this.publication = publication; }
}
