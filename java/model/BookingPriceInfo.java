package model;

public class BookingPriceInfo {

    private final int bookingId;
    private final double basePrice;
    private final double seasonalSurcharge;
    private final double discountAmount;
    private final double finalPrice;
    private final double discountRate;
    private final String membershipLevel;
    private final long nights;
    private final long seasonalNights;

    public BookingPriceInfo(
            int bookingId,
            double basePrice,
            double seasonalSurcharge,
            double discountAmount,
            double finalPrice,
            double discountRate,
            String membershipLevel,
            long nights,
            long seasonalNights) {

        this.bookingId = bookingId;
        this.basePrice = basePrice;
        this.seasonalSurcharge = seasonalSurcharge;
        this.discountAmount = discountAmount;
        this.finalPrice = finalPrice;
        this.discountRate = discountRate;
        this.membershipLevel = membershipLevel;
        this.nights = nights;
        this.seasonalNights = seasonalNights;
    }

    public int getBookingId() {
        return bookingId;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public double getSeasonalSurcharge() {
        return seasonalSurcharge;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public double getFinalPrice() {
        return finalPrice;
    }

    public double getDiscountRate() {
        return discountRate;
    }

    public String getMembershipLevel() {
        return membershipLevel;
    }

    public long getNights() {
        return nights;
    }

    public long getSeasonalNights() {
        return seasonalNights;
    }
}