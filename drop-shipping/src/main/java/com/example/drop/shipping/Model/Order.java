package com.example.drop.shipping.Model;

import java.time.Instant;
import java.util.UUID;

public class Order {
    private String id;
    private String productId;
    private String productDescription;
    private int quantity;
    private String customerId;
    private OrderStatus status;
    private double retailPriceAtOrder;
    private Instant createdAt;
    private Instant shippedAt;

    public Order() {}

    public Order(String productId, String productDescription, int quantity, String customerId, double retailPriceAtOrder) {
        this.id = UUID.randomUUID().toString();
        this.productId = productId;
        this.productDescription = productDescription;
        this.quantity = quantity;
        this.customerId = customerId;
        this.retailPriceAtOrder = retailPriceAtOrder;
        this.status = OrderStatus.NEW;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public String getProductDescription() { return productDescription; }
    public void setProductDescription(String productDescription) { this.productDescription = productDescription; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public double getRetailPriceAtOrder() { return retailPriceAtOrder; }
    public void setRetailPriceAtOrder(double retailPriceAtOrder) { this.retailPriceAtOrder = retailPriceAtOrder; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getShippedAt() { return shippedAt; }
    public void setShippedAt(Instant shippedAt) { this.shippedAt = shippedAt; }
}