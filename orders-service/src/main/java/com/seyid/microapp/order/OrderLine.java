package com.seyid.microapp.order;

import jakarta.persistence.Embeddable;

import java.math.BigDecimal;

/** Nom et prix sont figés au moment de l'achat : modifier le catalogue ne change pas les commandes passées. */
@Embeddable
public class OrderLine {
    private Long productId;
    private String productName;
    private BigDecimal unitPrice;
    private int quantity;

    protected OrderLine() {}
    public OrderLine(Long productId, String productName, BigDecimal unitPrice, int quantity) {
        this.productId = productId; this.productName = productName;
        this.unitPrice = unitPrice; this.quantity = quantity;
    }

    public Long getProductId() { return productId; }
    public String getProductName() { return productName; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
    public BigDecimal getSubtotal() { return unitPrice.multiply(BigDecimal.valueOf(quantity)); }
}
