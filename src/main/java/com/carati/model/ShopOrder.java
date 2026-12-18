package com.carati.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * A reservation / order. Named ShopOrder because ORDER is a reserved word in SQL.
 * The contact details are copied onto the order, so the order always shows who reserved it.
 */
@Entity
@Table(name = "orders")
public class ShopOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The private code the shopper gets after reserving, used to look the order up and to collect it. */
    @Column(nullable = false, unique = true, length = 12)
    private String lookupCode;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @Column(nullable = false, length = 120)
    private String contactName;

    @Column(nullable = false, length = 20)
    private String contactPhone;

    private String contactEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(nullable = false)
    private LocalDateTime reservedUntil;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** When it was confirmed, cancelled or expired, and by which staff member (none when expired). */
    private LocalDateTime closedAt;
    private String closedBy;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<OrderItem> items = new ArrayList<>();

    @Version
    private Long version;

    protected ShopOrder() {
    }

    public ShopOrder(String lookupCode, String contactName, String contactPhone, String contactEmail,
                     LocalDateTime reservedUntil) {
        this.lookupCode = lookupCode;
        this.contactName = contactName;
        this.contactPhone = contactPhone;
        this.contactEmail = contactEmail;
        this.reservedUntil = reservedUntil;
    }

    public void addItem(OrderItem item) {
        item.setOrder(this);
        items.add(item);
        total = total.add(item.getPriceAtPurchase());
    }

    public boolean isPending() {
        return status == OrderStatus.PENDING;
    }

    public Long getId() { return id; }
    public String getLookupCode() { return lookupCode; }
    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    public String getContactName() { return contactName; }
    public String getContactPhone() { return contactPhone; }
    public String getContactEmail() { return contactEmail; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public BigDecimal getTotal() { return total; }
    public LocalDateTime getReservedUntil() { return reservedUntil; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
    public String getClosedBy() { return closedBy; }
    public void setClosedBy(String closedBy) { this.closedBy = closedBy; }
    public List<OrderItem> getItems() { return items; }
}
