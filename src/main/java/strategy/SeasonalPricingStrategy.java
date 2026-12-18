package strategy;

/**
 * Applies a 20% surcharge during high-demand seasons.
 */
public class SeasonalPricingStrategy implements BillingStrategy {

    private static final double SEASONAL_RATE = 1.20;

    @Override
    public double calculate(double basePrice) {
        return basePrice * SEASONAL_RATE;
    }
}