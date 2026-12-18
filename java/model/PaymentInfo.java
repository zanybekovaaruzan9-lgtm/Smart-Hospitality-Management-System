
package model;

import java.sql.Timestamp;

public class PaymentInfo {

    private int paymentId;
    private String guestName;
    private int bookingId;
    private double amount;
    private Timestamp paymentDate;
    private String paymentMethod;
    private String paymentStatus;
    private boolean pointsAwarded;

    public PaymentInfo(
            int paymentId,
            String guestName,
            int bookingId,
            double amount,
            Timestamp paymentDate,
            String paymentMethod,
            String paymentStatus,
            boolean pointsAwarded) {

        this.paymentId = paymentId;
        this.guestName = guestName;
        this.bookingId = bookingId;
        this.amount = amount;
        this.paymentDate = paymentDate == null
                ? null
                : Timestamp.from(paymentDate.toInstant());
        this.paymentMethod = paymentMethod;
        this.paymentStatus = paymentStatus;
        this.pointsAwarded = pointsAwarded;
    }

    public int getPaymentId() {
        return paymentId;
    }

    public String getGuestName() {
        return guestName;
    }

    public int getBookingId() {
        return bookingId;
    }

    public double getAmount() {
        return amount;
    }

    public Timestamp getPaymentDate() {
        return paymentDate == null
                ? null
                : Timestamp.from(paymentDate.toInstant());
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public boolean isPointsAwarded() {
        return pointsAwarded;
    }
}
