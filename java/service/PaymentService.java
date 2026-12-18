
package service;

import adapter.LegacyPaymentSystem;
import adapter.PaymentAdapter;
import adapter.PaymentProcessor;
import database.DatabaseConnection;
import observer.EventType;
import observer.SystemNotifications;

import java.sql.*;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import model.PaymentInfo;

@Service
public class PaymentService {

    private static final Logger logger =
            LoggerFactory.getLogger(PaymentService.class);

    private final PaymentProcessor paymentProcessor =
            new PaymentAdapter(new LegacyPaymentSystem());

    // Check test card details for payment simulation
    private boolean isValidTestCard(
            String cardNumber,
            String expiryDate,
            String cvv) {

        if (!"4242424242424242".equals(cardNumber)
                || !"123".equals(cvv)
                || expiryDate == null) {
            return false;
        }

        try {
            YearMonth expiry = YearMonth.parse(
                    expiryDate,
                    DateTimeFormatter.ofPattern("MM/yy")
            );

            return !expiry.isBefore(YearMonth.now());

        } catch (DateTimeParseException e) {
            return false;
        }
    }

    // Process payment and save its result
    public String makePayment(
            int bookingId,
            double amount,
            String method,
            String cardNumber,
            String expiryDate,
            String cvv) throws SQLException {

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero."
            );
        }

        if (!"Card".equals(method) && !"Cash".equals(method)) {
            throw new IllegalArgumentException("Invalid payment method.");
        }

        String paymentStatus;
        boolean pointsAwarded = false;

        int guestId;
        double bookingTotal;
        String guestName;

        // Get booking information
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "SELECT b.guest_id, b.total_price, g.full_name " +
                             "FROM bookings b " +
                             "JOIN guests g ON b.guest_id = g.guest_id " +
                             "WHERE b.booking_id = ? AND b.booking_status = 'Confirmed'")) {

            stmt.setInt(1, bookingId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException(
                            "Booking not found or is not confirmed."
                    );
                }

                guestId = rs.getInt("guest_id");
                bookingTotal = rs.getDouble("total_price");
                guestName = rs.getString("full_name");
            }
        }

        // Include room service orders in the payment amount
        double serviceTotal = getRoomServiceTotal(bookingId);
        double expectedTotal = bookingTotal + serviceTotal;

        if (Math.abs(amount - expectedTotal) > 0.01) {
            throw new IllegalArgumentException(
                    "Payment amount does not match the booking total."
            );
        }

        // Determine payment status
        if ("Cash".equals(method)) {
            paymentStatus = "Pending";

        } else if (isValidTestCard(cardNumber, expiryDate, cvv)) {
            paymentStatus = "Paid";
            pointsAwarded = true;

        } else {
            paymentStatus = "Failed";
        }

        // Save payment information
        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try {
                // Prevent duplicate successful payments
                try (PreparedStatement checkStmt = conn.prepareStatement(
                        "SELECT COUNT(*) FROM payments " +
                                "WHERE booking_id = ? AND payment_status = 'Paid'")) {

                    checkStmt.setInt(1, bookingId);

                    try (ResultSet rs = checkStmt.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            throw new IllegalArgumentException(
                                    "This booking has already been paid."
                            );
                        }
                    }
                }

                // Call the payment adapter only for a valid card payment
                if ("Paid".equals(paymentStatus)) {
                    paymentProcessor.pay(amount);
                }

                // Insert payment record
                try (PreparedStatement insertStmt = conn.prepareStatement(
                        "INSERT INTO payments " +
                                "(booking_id, amount, payment_method, payment_status, points_awarded) " +
                                "VALUES (?, ?, ?, ?, ?)")) {

                    insertStmt.setInt(1, bookingId);
                    insertStmt.setDouble(2, amount);
                    insertStmt.setString(3, method);
                    insertStmt.setString(4, paymentStatus);
                    insertStmt.setBoolean(5, pointsAwarded);

                    insertStmt.executeUpdate();
                }

                // Award loyalty points only after successful card payment
                if ("Paid".equals(paymentStatus)) {

                    int points = (int) (amount / 10);

                    try (PreparedStatement updatePoints = conn.prepareStatement(
                            "UPDATE loyalty_accounts " +
                                    "SET points = points + ?, " +
                                    "membership_level = CASE " +
                                    "WHEN points + ? >= 1000 THEN 'Gold' " +
                                    "WHEN points + ? >= 500 THEN 'Silver' " +
                                    "ELSE 'Basic' END " +
                                    "WHERE guest_id = ?")) {

                        updatePoints.setInt(1, points);
                        updatePoints.setInt(2, points);
                        updatePoints.setInt(3, points);
                        updatePoints.setInt(4, guestId);

                        int updated = updatePoints.executeUpdate();

                        if (updated == 0) {
                            throw new SQLException(
                                    "Loyalty account not found for this guest."
                            );
                        }
                    }
                }

                conn.commit();

            } catch (SQLException | IllegalArgumentException e) {
                conn.rollback();
                throw e;

            } finally {
                conn.setAutoCommit(true);
            }
        }

        // Send notification after successful database transaction
        if ("Paid".equals(paymentStatus)) {

            SystemNotifications.notifyPayment(
                    guestName,
                    "Payment completed successfully. Amount: $" + amount
            );

            System.out.println("Payment successful!");
            System.out.println("Loyalty points awarded: " + (int) (amount / 10));

        } else if ("Pending".equals(paymentStatus)) {

            System.out.println("Cash payment is pending at the hotel.");

        } else {

            System.out.println("Card payment failed. Please check your card details.");
        }

        return paymentStatus;
    }
    // Verify that a booking belongs to the specified guest
    public boolean isBookingOwnedByGuest(
            int bookingId,
            int guestId) throws SQLException {

        String sql = """
            SELECT EXISTS (
                SELECT 1
                FROM bookings
                WHERE booking_id = ?
                  AND guest_id = ?
            )
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, bookingId);
            stmt.setInt(2, guestId);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    // Calculate total room service orders for a booking
    public double getRoomServiceTotal(int bookingId) throws SQLException {

        String sql =
                "SELECT COALESCE(SUM(rso.quantity * rs.price), 0) " +
                        "FROM room_service_orders rso " +
                        "JOIN room_services rs ON rso.service_id = rs.service_id " +
                        "WHERE rso.booking_id = ? " +
                        "AND rso.order_status <> 'Cancelled'";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, bookingId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble(1);
                }
            }
        }

        return 0.0;
    }

    // Cancel booking and refund successful payments
    // Cancel booking using its ID
    public boolean cancelBookingAndRefund(int bookingId) throws SQLException {
        return cancelBookingAndRefundInternal(bookingId, null);
    }

    // Cancel booking only if it belongs to the specified guest
    public boolean cancelBookingAndRefund(
            int bookingId,
            int guestId) throws SQLException {

        return cancelBookingAndRefundInternal(bookingId, guestId);
    }

    // Shared cancellation and refund logic
    private boolean cancelBookingAndRefundInternal(
            int bookingId,
            Integer guestId) throws SQLException {

        boolean refunded = false;

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try {
                // Cancel only a confirmed booking
                // If guestId is provided, also verify its ownership
                String bookingSql =
                        "UPDATE bookings "
                                + "SET booking_status = 'Cancelled' "
                                + "WHERE booking_id = ? "
                                + "AND booking_status = 'Confirmed' "
                                + "AND (CAST(? AS INTEGER) IS NULL OR guest_id = ?)";

                try (PreparedStatement bookingStmt =
                             conn.prepareStatement(bookingSql)) {

                    bookingStmt.setInt(1, bookingId);
                    bookingStmt.setObject(2, guestId, Types.INTEGER); // null = без проверки владельца
                    bookingStmt.setObject(3, guestId, Types.INTEGER);

                    int updated = bookingStmt.executeUpdate();

                    if (updated == 0) {
                        throw new SQLException(
                                "Booking not found, already cancelled, "
                                        + "or does not belong to this guest."
                        );
                    }
                }

                // Check whether the booking has a successful payment
                try (PreparedStatement checkStmt = conn.prepareStatement(
                        "SELECT COUNT(*) FROM payments "
                                + "WHERE booking_id = ? "
                                + "AND payment_status = 'Paid'")) {

                    checkStmt.setInt(1, bookingId);

                    try (ResultSet rs = checkStmt.executeQuery()) {

                        if (rs.next() && rs.getInt(1) > 0) {
                            refunded = true;
                        }
                    }
                }

                // Update successful payments to Refunded
                try (PreparedStatement paymentStmt = conn.prepareStatement(
                        "UPDATE payments "
                                + "SET payment_status = 'Refunded' "
                                + "WHERE booking_id = ? "
                                + "AND payment_status = 'Paid'")) {

                    paymentStmt.setInt(1, bookingId);
                    paymentStmt.executeUpdate();
                }

                conn.commit();

            } catch (SQLException e) {

                conn.rollback();
                throw e;

            } finally {
                conn.setAutoCommit(true);
            }
        }

        // Notify only after successful transaction
        SystemNotifications.notifyPayment(
                "Booking #" + bookingId,
                refunded
                        ? "Booking cancelled. Payment status changed to Refunded."
                        : "Booking cancelled. No refund was necessary."
        );

        return refunded;
    }

    // Display payment history
    public void showPaymentHistory() {

        List<PaymentInfo> payments = getAllPayments();

        for (PaymentInfo payment : payments) {
            System.out.println(payment);
        }
    }

    // Get all payment records
    public List<PaymentInfo> getAllPayments() {

        List<PaymentInfo> payments = new ArrayList<>();

        String sql =
                "SELECT p.payment_id, g.full_name, p.booking_id, " +
                        "p.amount, p.payment_date, p.payment_method, " +
                        "p.payment_status, p.points_awarded " +
                        "FROM payments p " +
                        "LEFT JOIN bookings b ON p.booking_id = b.booking_id " +
                        "LEFT JOIN guests g ON b.guest_id = g.guest_id " +
                        "ORDER BY p.payment_date DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {

                PaymentInfo payment = new PaymentInfo(
                        rs.getInt("payment_id"),
                        rs.getString("full_name") != null
                                ? rs.getString("full_name")
                                : "Unknown guest",
                        rs.getInt("booking_id"),
                        rs.getDouble("amount"),
                        rs.getTimestamp("payment_date"),
                        rs.getString("payment_method"),
                        rs.getString("payment_status"),
                        rs.getBoolean("points_awarded")
                );

                payments.add(payment);
            }

        } catch (SQLException e) {
            logger.error("Unable to retrieve payment records.", e);
        }

        return payments;
    }

    // Get the five most recent payment records
    public List<PaymentInfo> getRecentPayments() {

        List<PaymentInfo> payments = new ArrayList<>();

        String sql =
                "SELECT p.payment_id, g.full_name, p.booking_id, " +
                        "p.amount, p.payment_date, p.payment_method, " +
                        "p.payment_status, p.points_awarded " +
                        "FROM payments p " +
                        "LEFT JOIN bookings b ON p.booking_id = b.booking_id " +
                        "LEFT JOIN guests g ON b.guest_id = g.guest_id " +
                        "ORDER BY p.payment_date DESC " +
                        "LIMIT 5";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {

                PaymentInfo payment = new PaymentInfo(
                        rs.getInt("payment_id"),
                        rs.getString("full_name") != null
                                ? rs.getString("full_name")
                                : "Unknown guest",
                        rs.getInt("booking_id"),
                        rs.getDouble("amount"),
                        rs.getTimestamp("payment_date"),
                        rs.getString("payment_method"),
                        rs.getString("payment_status"),
                        rs.getBoolean("points_awarded")
                );

                payments.add(payment);
            }

        } catch (SQLException e) {
            logger.error("Unable to retrieve recent payment records.", e);
        }

        return payments;
    }
}
