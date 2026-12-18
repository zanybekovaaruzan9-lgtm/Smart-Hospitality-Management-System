package strategy;

/**
 * Applies a loyalty discount based on membership level.
 */
public final class MemberDiscountStrategy implements BillingStrategy {

    private final double discountRate;

    public MemberDiscountStrategy(double discountRate) {
        if (discountRate < 0 || discountRate > 1) {
            throw new IllegalArgumentException(
                    "Discount rate must be between 0 and 1.");
        }

        this.discountRate = discountRate;
    }

    @Override
    public double calculate(double basePrice) {
        return basePrice * (1 - discountRate);
    }
}