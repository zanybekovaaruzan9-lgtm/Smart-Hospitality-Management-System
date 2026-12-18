
package model;

public class RoomInfo {

    private int roomId;
    private int roomNumber;
    private String roomType;
    private double pricePerNight;
    private String roomStatus;
    private int capacity;

    // Constructor for existing room queries
    public RoomInfo(
            int roomId,
            int roomNumber,
            String roomType,
            double pricePerNight,
            String roomStatus) {

        this(roomId, roomNumber, roomType, pricePerNight,
                roomStatus, 0);
    }

    // Constructor with room capacity
    public RoomInfo(
            int roomId,
            int roomNumber,
            String roomType,
            double pricePerNight,
            String roomStatus,
            int capacity) {

        this.roomId = roomId;
        this.roomNumber = roomNumber;
        this.roomType = roomType;
        this.pricePerNight = pricePerNight;
        this.roomStatus = roomStatus;
        this.capacity = capacity;
    }

    public int getRoomId() {
        return roomId;
    }

    public int getRoomNumber() {
        return roomNumber;
    }

    public String getRoomType() {
        return roomType;
    }

    public double getPricePerNight() {
        return pricePerNight;
    }

    public String getRoomStatus() {
        return roomStatus;
    }

    public int getCapacity() {
        return capacity;
    }
}
