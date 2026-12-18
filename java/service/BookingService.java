package service;

import database.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import observer.EventType;
import observer.SystemNotifications;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;

import model.BookingPriceInfo;
import strategy.BillingContext;
import strategy.SeasonalPricingStrategy;
import strategy.MemberDiscountStrategy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import java.util.Locale;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;

@Service
public class BookingService {

    private static final String CODE_CHARACTERS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    private static final SecureRandom RANDOM = new SecureRandom();

    // Generate a unique-looking confirmation code
    private String generateConfirmationCode() {

        StringBuilder code = new StringBuilder("SHMS-");

        for (int i = 0; i < 10; i++) {
            int index = RANDOM.nextInt(CODE_CHARACTERS.length());
            code.append(CODE_CHARACTERS.charAt(index));
        }

        return code.toString();
    }

    // Check whether a room is available for selected dates
    public boolean isRoomAvailable(
            int roomId, LocalDate checkIn, LocalDate checkOut) throws SQLException {

        String sql = """
        SELECT COUNT(*)
        FROM rooms r
        WHERE r.room_id = ?
          AND r.room_status = 'Clean'
          AND NOT EXISTS (
              SELECT 1
              FROM bookings b
              WHERE b.room_id = r.room_id
                AND b.booking_status = 'Confirmed'
                AND ? < b.check_out
                AND ? > b.check_in
          )
    """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, roomId);
            ps.setDate(2, Date.valueOf(checkIn));
            ps.setDate(3, Date.valueOf(checkOut));

            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }


    // Create a new booking
    // Keep the existing method for compatibility
    public int createBooking(
            int guestId, int roomId,
            LocalDate checkIn, LocalDate checkOut) throws SQLException {

        return createBookingWithPricing(
                guestId, roomId, checkIn, checkOut
        ).getBookingId();
    }


    // Create a booking and return its price breakdown
    @SuppressFBWarnings(
            value = "IMPROPER_UNICODE",
            justification = "Membership level comes from a fixed set of ASCII values")
    public BookingPriceInfo createBookingWithPricing(
            int guestId, int roomId,
            LocalDate checkIn, LocalDate checkOut) throws SQLException {

        if (!checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException(
                    "Check-out date must be after check-in date.");
        }

        String roomSql = """
        SELECT price_per_night
        FROM rooms
        WHERE room_id = ?
          AND room_status = 'Clean'
        FOR UPDATE
    """;

        String bookingSql = """
        INSERT INTO bookings
            (guest_id, room_id, check_in, check_out, total_price,
             booking_status, confirmation_code)
        VALUES (?, ?, ?, ?, ?, 'Confirmed', ?)
        RETURNING booking_id
    """;

        int bookingId;
        String guestName;

        double basePrice;
        double seasonalSurcharge;
        double discountAmount;
        double finalPrice;
        double discountRate;

        long nights;
        long seasonalNights;

        String membershipLevel;

        try (Connection con = DatabaseConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                double pricePerNight;

                // Get room price
                try (PreparedStatement ps = con.prepareStatement(roomSql)) {

                    ps.setInt(1, roomId);

                    try (ResultSet rs = ps.executeQuery()) {

                        if (!rs.next()) {
                            throw new SQLException(
                                    "Room not found or under maintenance.");
                        }

                        pricePerNight = rs.getDouble("price_per_night");
                    }
                }

                // Check availability inside the transaction
                String availabilitySql = """
                SELECT COUNT(*)
                FROM bookings
                WHERE room_id = ?
                  AND booking_status = 'Confirmed'
                  AND ? < check_out
                  AND ? > check_in
            """;

                try (PreparedStatement ps =
                             con.prepareStatement(availabilitySql)) {

                    ps.setInt(1, roomId);
                    ps.setDate(2, Date.valueOf(checkIn));
                    ps.setDate(3, Date.valueOf(checkOut));

                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();

                        if (rs.getInt(1) > 0) {
                            throw new SQLException(
                                    "Room is already booked for these dates.");
                        }
                    }
                }

                // Calculate number of nights
                nights = java.time.temporal.ChronoUnit.DAYS
                        .between(checkIn, checkOut);

                // Calculate base accommodation price
                basePrice = roundPrice(pricePerNight * nights);

                // Count nights that belong to high season
                seasonalNights = 0;

                for (LocalDate date = checkIn;
                     date.isBefore(checkOut);
                     date = date.plusDays(1)) {

                    if (isSeasonalNight(date)) {
                        seasonalNights++;
                    }
                }

                // Apply seasonal pricing strategy
                BillingContext billingContext = new BillingContext();

                billingContext.setStrategy(new SeasonalPricingStrategy());

                double seasonalPrice = basePrice;

                if (seasonalNights > 0) {

                    double seasonalNightPrice =
                            billingContext.executeBilling(pricePerNight);

                    seasonalPrice = basePrice
                            + (seasonalNightPrice - pricePerNight) * seasonalNights;
                }

                seasonalSurcharge = roundPrice(
                        seasonalPrice - basePrice
                );

                // Get current loyalty membership level
                membershipLevel = getMembershipLevel(con, guestId);

                // Determine discount based on membership level
                discountRate = switch (membershipLevel.toLowerCase(Locale.ROOT)) {
                    case "silver" -> 0.05;
                    case "gold" -> 0.10;
                    default -> 0.00;
                };

                // Apply loyalty discount after seasonal surcharge
                billingContext.setStrategy(
                        new MemberDiscountStrategy(discountRate)
                );

                double priceAfterDiscount =
                        billingContext.executeBilling(
                                basePrice + seasonalSurcharge
                        );

                discountAmount = roundPrice(
                        basePrice + seasonalSurcharge - priceAfterDiscount
                );

                finalPrice = roundPrice(
                        basePrice + seasonalSurcharge - discountAmount
                );

                // Generate confirmation code and save booking
                String confirmationCode = generateConfirmationCode();

                try (PreparedStatement ps =
                             con.prepareStatement(bookingSql)) {

                    ps.setInt(1, guestId);
                    ps.setInt(2, roomId);
                    ps.setDate(3, Date.valueOf(checkIn));
                    ps.setDate(4, Date.valueOf(checkOut));
                    ps.setDouble(5, finalPrice);
                    ps.setString(6, confirmationCode);

                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        bookingId = rs.getInt("booking_id");
                    }
                }

                guestName = getGuestName(guestId);

                con.commit();

            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;

            } finally {
                con.setAutoCommit(true);
            }
        }

        // Notify guest only after successful database commit
        SystemNotifications.notifyGuest(
                guestName,
                EventType.BOOKING_CONFIRMED,
                "Your booking #" + bookingId + " has been confirmed."
        );

        return new BookingPriceInfo(
                bookingId,
                basePrice,
                seasonalSurcharge,
                discountAmount,
                finalPrice,
                discountRate,
                membershipLevel,
                nights,
                seasonalNights
        );
    }

    // Check whether a night belongs to a high season
    private boolean isSeasonalNight(LocalDate date) {

        int month = date.getMonthValue();
        int day = date.getDayOfMonth();

        // Summer season: June 25 - August 25
        boolean summerSeason =
                (month == 6 && day >= 25)
                        || month == 7
                        || (month == 8 && day <= 25);

        // New Year season: December 25 - January 10
        boolean newYearSeason =
                (month == 12 && day >= 25)
                        || (month == 1 && day <= 10);

        return summerSeason || newYearSeason;
    }


    // Get guest membership level
    private String getMembershipLevel(
            Connection con, int guestId) throws SQLException {

        String sql = """
        SELECT membership_level
        FROM loyalty_accounts
        WHERE guest_id = ?
    """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, guestId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getString("membership_level");
                }
            }
        }

        return "Basic";
    }


    // Round price to two decimal places
    private double roundPrice(double price) {
        return Math.round(price * 100.0) / 100.0;
    }
    // Get total price of a confirmed booking
    public double getBookingTotalPrice(int bookingId) throws SQLException {

        String sql = """
        SELECT total_price
        FROM bookings
        WHERE booking_id = ?
          AND booking_status = 'Confirmed'
    """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, bookingId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getDouble("total_price");
                }

                throw new SQLException(
                        "Booking not found or not confirmed.");
            }
        }
    }

    // Get the number of nights in a booking
    public long getBookingNights(int bookingId) throws SQLException {

        String sql = """
        SELECT check_in, check_out
        FROM bookings
        WHERE booking_id = ?
    """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, bookingId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    LocalDate checkIn =
                            rs.getDate("check_in").toLocalDate();

                    LocalDate checkOut =
                            rs.getDate("check_out").toLocalDate();

                    return java.time.temporal.ChronoUnit.DAYS
                            .between(checkIn, checkOut);
                }

                throw new SQLException("Booking not found.");
            }
        }
    }

    // Get room price per night for a booking
    public double getRoomPricePerNight(int bookingId) throws SQLException {

        String sql = """
        SELECT r.price_per_night
        FROM bookings b
        JOIN rooms r ON b.room_id = r.room_id
        WHERE b.booking_id = ?
    """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, bookingId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getDouble("price_per_night");
                }

                throw new SQLException("Booking or room not found.");
            }
        }
    }

    // Get confirmation code by booking ID
    public String getConfirmationCode(int bookingId) throws SQLException {

        String sql = """
        SELECT confirmation_code
        FROM bookings
        WHERE booking_id = ?
    """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, bookingId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getString("confirmation_code");
                }

                throw new SQLException("Confirmation code not found.");
            }
        }
    }

    // Cancel an existing booking
    public boolean cancelBooking(int bookingId) throws SQLException {

        String sql = """
        UPDATE bookings
        SET booking_status = 'Cancelled'
        WHERE booking_id = ?
          AND booking_status = 'Confirmed'
    """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, bookingId);

            int rows = ps.executeUpdate();

            if (rows == 0) {
                System.out.println("Booking not found or already cancelled.");
                return false;
            } else {
                System.out.println("Booking cancelled successfully.");
                return true;
            }
        }
    }

    private String getGuestName(int guestId) throws SQLException {

        String sql = """
            SELECT full_name
            FROM guests
            WHERE guest_id = ?
            """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, guestId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getString("full_name");
                }
            }
        }

        return "Guest";
    }

    public boolean hasActiveBooking(int roomId) throws SQLException {

        String sql = """
        SELECT COUNT(*)
        FROM bookings
        WHERE room_id = ?
          AND booking_status = 'Confirmed'
          AND CURRENT_DATE >= check_in
          AND CURRENT_DATE < check_out
    """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, roomId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }

        return false;
    }

    // Find an active booking using guest email and confirmation code
    public int findBookingIdByConfirmation(
            String email, String confirmationCode) throws SQLException {

        String sql = """
        SELECT b.booking_id
        FROM bookings b
        JOIN guests g ON b.guest_id = g.guest_id
        WHERE LOWER(TRIM(g.email)) = LOWER(TRIM(?))
          AND UPPER(b.confirmation_code) = UPPER(TRIM(?))
          AND b.booking_status = 'Confirmed'
    """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, email);
            ps.setString(2, confirmationCode);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getInt("booking_id");
                }

                throw new SQLException(
                        "Booking not found or not eligible for cancellation.");
            }
        }
    }
    // Get all confirmed bookings belonging to an email address
    public List<Map<String, Object>> getConfirmedBookingsByEmail(
            String email) throws SQLException {

        String sql = """
        SELECT
            b.booking_id,
            b.room_id,
            r.room_number,
            r.room_type,
            b.check_in,
            b.check_out,
            b.total_price
        FROM bookings b
        JOIN guests g ON b.guest_id = g.guest_id
        JOIN rooms r ON b.room_id = r.room_id
        WHERE LOWER(TRIM(g.email)) = LOWER(TRIM(?))
          AND b.booking_status = 'Confirmed'
        ORDER BY b.check_in DESC
        """;

        List<Map<String, Object>> bookings = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    Map<String, Object> booking = new HashMap<>();

                    booking.put("booking_id", rs.getInt("booking_id"));
                    booking.put("room_id", rs.getInt("room_id"));
                    booking.put("room_number", rs.getString("room_number"));
                    booking.put("room_type", rs.getString("room_type"));
                    booking.put("check_in", rs.getDate("check_in").toLocalDate());
                    booking.put("check_out", rs.getDate("check_out").toLocalDate());
                    booking.put("total_price", rs.getDouble("total_price"));

                    bookings.add(booking);
                }
            }
        }

        return bookings;
    }


    // Verify that a confirmed booking belongs to the specified email
    public boolean isConfirmedBookingOwnedByEmail(
            int bookingId, String email) throws SQLException {

        String sql = """
        SELECT COUNT(*)
        FROM bookings b
        JOIN guests g ON b.guest_id = g.guest_id
        WHERE b.booking_id = ?
          AND LOWER(TRIM(g.email)) = LOWER(TRIM(?))
          AND b.booking_status = 'Confirmed'
        """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, bookingId);
            ps.setString(2, email);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

}

