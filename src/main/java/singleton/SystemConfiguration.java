
package singleton;

/**
 * Singleton Pattern (System Configuration Manager).
 * Ensures a single global instance for system-wide settings.
 */
public class SystemConfiguration {

    // Configuration data
    private volatile String hotelName;
    private volatile double taxRate;
    private volatile String currency;

    // Private constructor prevents external instantiation.
    private SystemConfiguration() {
        this.hotelName = "SHMS Hotel";
        this.taxRate = 0.10;
        this.currency = "USD";
    }

    // Lazy initialization using the holder pattern.
    private static class InstanceHolder {
        private static final SystemConfiguration INSTANCE =
                new SystemConfiguration();
    }

    // Global access point to the single instance.
    public static SystemConfiguration getInstance() {
        return InstanceHolder.INSTANCE;
    }

    // Getters and setters
    public String getHotelName() {
        return hotelName;
    }

    public void setHotelName(String hotelName) {
        this.hotelName = hotelName;
    }

    public double getTaxRate() {
        return taxRate;
    }

    public void setTaxRate(double taxRate) {
        this.taxRate = taxRate;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    @Override
    public String toString() {
        return "SystemConfiguration{" +
                "hotelName='" + hotelName + '\'' +
                ", taxRate=" + taxRate +
                ", currency='" + currency + '\'' +
                '}';
    }
}
