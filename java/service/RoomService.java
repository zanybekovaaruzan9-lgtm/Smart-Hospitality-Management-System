package service;

import database.DatabaseConnection;

import java.sql.*;
import observer.EventType;
import observer.SystemNotifications;

public class RoomService {

    // Display available services
    public void showServices() throws SQLException {

        String sql = "SELECT * FROM room_services ORDER BY service_id";

        try (Connection con = DatabaseConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                System.out.println(
                        rs.getInt("service_id") + ". " +
                                rs.getString("service_name") +
                                " - $" + rs.getDouble("price")
                );
            }
        }
    }

    // Create a service order
    public void createOrder(
            int bookingId, int serviceId, int quantity)
            throws SQLException {

        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }

        String sql = """
            INSERT INTO room_service_orders
            (booking_id, service_id, quantity, order_status)
            SELECT ?, ?, ?, 'Pending'
            WHERE EXISTS (
                SELECT 1 FROM bookings
                WHERE booking_id = ?
                  AND booking_status = 'Confirmed'
            )
            AND EXISTS (
                SELECT 1 FROM room_services
                WHERE service_id = ?
            )
        """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, bookingId);
            ps.setInt(2, serviceId);
            ps.setInt(3, quantity);
            ps.setInt(4, bookingId);
            ps.setInt(5, serviceId);

            int rows = ps.executeUpdate();

            if (rows > 0) {

                System.out.println("Room service order created.");

                SystemNotifications.notifyStaff(
                        EventType.ROOM_SERVICE_ORDER_CREATED,
                        "A new room service order was created. "
                                + "Booking ID: " + bookingId
                                + ", Service ID: " + serviceId
                                + ", Quantity: " + quantity
                );

            } else {
                System.out.println("Invalid booking or service ID.");
            }
        }
    }


    // Update order status
    public void updateOrderStatus(int orderId, String status)
            throws SQLException {

        if (!status.equals("Pending")
                && !status.equals("In Progress")
                && !status.equals("Completed")
                && !status.equals("Cancelled")) {

            throw new IllegalArgumentException(
                    "Invalid order status.");
        }

        String sql = """
            UPDATE room_service_orders
            SET order_status = ?
            WHERE order_id = ?
        """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setInt(2, orderId);

            int rows = ps.executeUpdate();

            if (rows > 0) {
                System.out.println("Order status updated.");
            } else {
                System.out.println("Order not found.");
            }
        }
    }


    // Display orders
    public void showOrders() throws SQLException {
        String sql = """
            SELECT o.order_id, g.full_name, s.service_name,
                   o.quantity, o.order_status
            FROM room_service_orders o
            JOIN bookings b ON o.booking_id = b.booking_id
            JOIN guests g ON b.guest_id = g.guest_id
            JOIN room_services s ON o.service_id = s.service_id
            ORDER BY o.order_id
        """;

        try (Connection con = DatabaseConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                System.out.println(
                        "Order: " + rs.getInt("order_id") +
                                " | Guest: " + rs.getString("full_name") +
                                " | Service: " + rs.getString("service_name") +
                                " | Quantity: " + rs.getInt("quantity") +
                                " | Status: " + rs.getString("order_status")
                );
            }
        }
    }
}

