package model;

import java.time.LocalDate;

public class BookingInfo {

    private int bookingId;
    private String guestName;
    private String email;
    private int roomNumber;
    private String roomType;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private double totalPrice;
    private String bookingStatus;

    public BookingInfo(
            int bookingId,
            String guestName,
            String email,
            int roomNumber,
            String roomType,
            LocalDate checkIn,
            LocalDate checkOut,
            double totalPrice,
            String bookingStatus) {

        this.bookingId = bookingId;
        this.guestName = guestName;
        this.email = email;
        this.roomNumber = roomNumber;
        this.roomType = roomType;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.totalPrice = totalPrice;
        this.bookingStatus = bookingStatus;
    }

    public int getBookingId() {
        return bookingId;
    }

    public String getGuestName() {
        return guestName;
    }

    public String getEmail() {
        return email;
    }

    public int getRoomNumber() {
        return roomNumber;
    }

    public String getRoomType() {
        return roomType;
    }

    public LocalDate getCheckIn() {
        return checkIn;
    }

    public LocalDate getCheckOut() {
        return checkOut;
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public String getBookingStatus() {
        return bookingStatus;
    }
}

