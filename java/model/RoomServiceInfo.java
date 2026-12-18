
package model;

public class RoomServiceInfo {

    private int serviceId;
    private String serviceName;
    private double price;

    public RoomServiceInfo(
            int serviceId,
            String serviceName,
            double price) {

        this.serviceId = serviceId;
        this.serviceName = serviceName;
        this.price = price;
    }

    public int getServiceId() {
        return serviceId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public double getPrice() {
        return price;
    }
}

