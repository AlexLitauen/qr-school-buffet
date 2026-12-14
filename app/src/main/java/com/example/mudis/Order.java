package com.example.mudis;

import java.util.List;

public class Order {
    private String orderId;
    private String userId;
    private List<String> items; // dishIDs only
    private double totalPrice;
    private String status;
    private long timestamp;

    public Order() {} // Needed for Firebase

    // Getters and setters...
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public String getOrderId() { return orderId; }
    public String getUserId() { return userId; }
    public List<String> getItems() { return items; }
    public double getTotalPrice() { return totalPrice; }
    public String getStatus() { return status; }
    public long getTimestamp() { return timestamp; }
}
