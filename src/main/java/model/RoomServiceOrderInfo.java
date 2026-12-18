
package model;

import java.sql.Timestamp;

public class RoomServiceOrderInfo {

    private int orderId;
    private int bookingId;
    private String serviceName;
    private int quantity;
    private double totalPrice;
    private Timestamp orderDate;
    private String orderStatus;

    public RoomServiceOrderInfo(
            int orderId,
            int bookingId,
            String serviceName,
            int quantity,
            double totalPrice,
            Timestamp orderDate,
            String orderStatus) {

        this.orderId = orderId;
        this.bookingId = bookingId;
        this.serviceName = serviceName;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.orderDate = orderDate == null
                ? null
                : Timestamp.from(orderDate.toInstant());
        this.orderStatus = orderStatus;
    }

    public int getOrderId() {
        return orderId;
    }

    public int getBookingId() {
        return bookingId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public Timestamp getOrderDate() {
        return orderDate == null
                ? null
                : Timestamp.from(orderDate.toInstant());
    }

    public String getOrderStatus() {
        return orderStatus;
    }
}

