package com.carati.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * One jewellery piece. Its price is not stored: it is calculated from today's gold rate
 * (see service/PricingService), exactly like the Node.js version.
 */
@Entity
@Table(name = "pieces")
public class Piece {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Engraved on the piece. Stored in capitals so "crt-r-0101" and "CRT-R-0101" are the same. */
    @Column(nullable = false, unique = true, length = 40)
    private String serialNumber;

    @Column(nullable = false, length = 120)
    private String title;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false)
    private Integer karat;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal weightGrams;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal makingChargePerGram;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal stoneValue;

    @Column(length = 2000)
    private String description;

    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Publication publication = Publication.PUBLISHED;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PieceStatus status = PieceStatus.AVAILABLE;

    /** Set when a piece is removed. We keep the row because old orders point at it. */
    private LocalDateTime deletedAt;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /**
     * Optimistic locking: Hibernate adds "WHERE version = ?" to every update, so if two
     * threads change the same piece at the same moment, the second one fails instead of
     * silently overwriting the first. (The reservation also takes a row lock; this is a second guard.)
     */
    @Version
    private Long version;

    protected Piece() {
    }

    public Piece(String serialNumber, String title, Category category, Integer karat, BigDecimal weightGrams,
                 BigDecimal makingChargePerGram, BigDecimal stoneValue) {
        this.serialNumber = serialNumber;
        this.title = title;
        this.category = category;
        this.karat = karat;
        this.weightGrams = weightGrams;
        this.makingChargePerGram = makingChargePerGram;
        this.stoneValue = stoneValue;
    }

    /** True when a shopper can put it in their basket and reserve it. */
    public boolean isBuyable() {
        return deletedAt == null && status == PieceStatus.AVAILABLE && publication == Publication.PUBLISHED;
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    /** The picture to show: the uploaded URL, or the catalogue photo named after the serial. */
    public String getPhoto() {
        if (imageUrl != null && !imageUrl.isBlank()) return imageUrl;
        return "/catalogue/placeholder.webp";
    }

    public Long getId() { return id; }
    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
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
    public PieceStatus getStatus() { return status; }
    public void setStatus(PieceStatus status) { this.status = status; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Long getVersion() { return version; }
}
