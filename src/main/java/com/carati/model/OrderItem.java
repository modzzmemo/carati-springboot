package com.carati.model;

import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * One piece on an order, with a snapshot of everything that made its price.
 * If the gold rate changes tomorrow, this line still shows what the customer agreed to pay.
 */
@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private ShopOrder order;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "piece_id")
    private Piece piece;

    @Column(nullable = false, length = 120)
    private String titleAtPurchase;

    @Column(nullable = false, length = 60)
    private String categoryAtPurchase;

    @Column(nullable = false)
    private Integer karatAtPurchase;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal goldRateAtPurchase;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal weightAtPurchase;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal makingChargePerGramAtPurchase;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal stoneValueAtPurchase;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal priceAtPurchase;

    protected OrderItem() {
    }

    /** Freezes the piece and the gold rate as they are right now. */
    public OrderItem(Piece piece, BigDecimal goldRate, BigDecimal price) {
        this.piece = piece;
        this.titleAtPurchase = piece.getTitle();
        this.categoryAtPurchase = piece.getCategory().getName();
        this.karatAtPurchase = piece.getKarat();
        this.goldRateAtPurchase = goldRate;
        this.weightAtPurchase = piece.getWeightGrams();
        this.makingChargePerGramAtPurchase = piece.getMakingChargePerGram();
        this.stoneValueAtPurchase = piece.getStoneValue();
        this.priceAtPurchase = price;
    }

    public Long getId() { return id; }
    public ShopOrder getOrder() { return order; }
    void setOrder(ShopOrder order) { this.order = order; }
    public Piece getPiece() { return piece; }
    public String getTitleAtPurchase() { return titleAtPurchase; }
    public String getCategoryAtPurchase() { return categoryAtPurchase; }
    public Integer getKaratAtPurchase() { return karatAtPurchase; }
    public BigDecimal getGoldRateAtPurchase() { return goldRateAtPurchase; }
    public BigDecimal getWeightAtPurchase() { return weightAtPurchase; }
    public BigDecimal getMakingChargePerGramAtPurchase() { return makingChargePerGramAtPurchase; }
    public BigDecimal getStoneValueAtPurchase() { return stoneValueAtPurchase; }
    public BigDecimal getPriceAtPurchase() { return priceAtPurchase; }
}
