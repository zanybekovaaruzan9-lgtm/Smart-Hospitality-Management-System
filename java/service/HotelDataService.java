
package service;

import database.DatabaseConnection;

import java.sql.*;

import model.RoomInfo;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

import model.RoomServiceInfo;

import model.RoomServiceOrderInfo;

import model.BookingInfo;

import java.time.LocalDate;

import java.util.Map;
import java.util.HashMap;

@Service
public class HotelDataService {

    public void showGuests() throws SQLException {

        String sql = "SELECT guest_id, full_name, email FROM guests ORDER BY guest_id";

        try (Connection con = DatabaseConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                System.out.println(
                        "ID: " + rs.getInt("guest_id") +
                                " | " + rs.getString("full_name") +
                                " | " + rs.getString("email")
                );
            }
        }
    }

    public void showRooms() throws SQLException {

        String sql = """
            SELECT room_id, room_number, room_type,
                   price_per_night, room_status
            FROM rooms
            ORDER BY room_number
        """;

        try (Connection con = DatabaseConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                System.out.println(
                        "ID: " + rs.getInt("room_id") +
                                " | Room: " + rs.getInt("room_number") +
                                " | Type: " + rs.getString("room_type") +
                                " | Price: $" + rs.getDouble("price_per_night") +
                                " | Status: " + rs.getString("room_status")
                );
            }
        }
    }


    public List<RoomInfo> getAllRooms() throws SQLException {

        List<RoomInfo> rooms = new ArrayList<>();

        String sql = """
        SELECT room_id, room_number, room_type,
               price_per_night, room_status
        FROM rooms
        ORDER BY room_number
    """;

        try (Connection con = DatabaseConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {

                RoomInfo room = new RoomInfo(
                        rs.getInt("room_id"),
                        rs.getInt("room_number"),
                        rs.getString("room_type"),
                        rs.getDouble("price_per_night"),
                        rs.getString("room_status")
                );

                rooms.add(room);
            }
        }

        return rooms;
    }
    public List<RoomInfo> getRoomsByType(String roomType) throws SQLException {

        List<RoomInfo> rooms = new ArrayList<>();

        String sql = """
        SELECT room_id, room_number, room_type,
               price_per_night, room_status
        FROM rooms
        WHERE room_type = ?
        ORDER BY room_number
    """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, roomType);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    RoomInfo room = new RoomInfo(
                            rs.getInt("room_id"),
                            rs.getInt("room_number"),
                            rs.getString("room_type"),
                            rs.getDouble("price_per_night"),
                            rs.getString("room_status")
                    );

                    rooms.add(room);
                }
            }
        }

        return rooms;
    }

    public List<RoomInfo> getAvailableRooms(
            LocalDate checkIn,
            LocalDate checkOut) throws SQLException {
        return getAvailableRooms(checkIn, checkOut, null);
    }

    public List<RoomInfo> getAvailableRooms(
            LocalDate checkIn,
            LocalDate checkOut,
            String roomType) throws SQLException {

        List<RoomInfo> rooms = new ArrayList<>();
        String selectedType = (roomType == null || roomType.isBlank())
                ? null : roomType;

        String sql = """
        SELECT r.room_id, r.room_number, r.room_type,
               r.price_per_night, r.room_status
        FROM rooms r
        WHERE r.room_status = 'Clean'
          AND (CAST(? AS VARCHAR) IS NULL OR r.room_type = ?)
          AND NOT EXISTS (
              SELECT 1
              FROM bookings b
              WHERE b.room_id = r.room_id
                AND b.booking_status = 'Confirmed'
                AND ? < b.check_out
                AND ? > b.check_in
          )
        ORDER BY r.room_number
    """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, selectedType);   // null -> фильтр по типу отключён
            ps.setString(2, selectedType);
            ps.setDate(3, Date.valueOf(checkIn));
            ps.setDate(4, Date.valueOf(checkOut));

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    RoomInfo room = new RoomInfo(
                            rs.getInt("room_id"),
                            rs.getInt("room_number"),
                            rs.getString("room_type"),
                            rs.getDouble("price_per_night"),
                            rs.getString("room_status")
                    );

                    rooms.add(room);
                }
            }
        }

        return rooms;
    }

    public RoomInfo getRoomById(int roomId) throws SQLException {

        String sql = """
        SELECT room_id, room_number, room_type,
               price_per_night, room_status, capacity
        FROM rooms
        WHERE room_id = ?
    """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, roomId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return new RoomInfo(
                            rs.getInt("room_id"),
                            rs.getInt("room_number"),
                            rs.getString("room_type"),
                            rs.getDouble("price_per_night"),
                            rs.getString("room_status"),
                            rs.getInt("capacity")
                    );
                }
            }
        }

        return null;
    }

    public void updateRoomStatus(int roomId, String status) throws SQLException {

        if (!status.equals("Clean")
                && !status.equals("Dirty")
                && !status.equals("Occupied")
                && !status.equals("Maintenance")
                && !status.equals("Temporarily Unavailable")) {
            throw new IllegalArgumentException("Invalid room status.");
        }

        String sql = """
        UPDATE rooms
        SET room_status = ?
        WHERE room_id = ?
    """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setInt(2, roomId);

            int rowsUpdated = ps.executeUpdate();

            if (rowsUpdated == 0) {
                throw new SQLException("Room not found.");
            }
        }
    }

    public List<RoomServiceInfo> getAllRoomServices() throws SQLException {

        String sql = """
        SELECT service_id, service_name, price
        FROM room_services
        ORDER BY service_id
    """;

        List<RoomServiceInfo> services = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                RoomServiceInfo service = new RoomServiceInfo(
                        rs.getInt("service_id"),
                        rs.getString("service_name"),
                        rs.getDouble("price")
                );

                services.add(service);
            }
        }

        return services;
    }

    public void createRoomServiceOrder(
            int bookingId,
            int serviceId,
            int quantity) throws SQLException {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero."
            );
        }

        String bookingSql = """
        SELECT COUNT(*)
        FROM bookings
        WHERE booking_id = ?
          AND booking_status = 'Confirmed'
    """;

        String serviceSql = """
        SELECT price
        FROM room_services
        WHERE service_id = ?
    """;

        String paymentSql = """
SELECT COUNT(*)
FROM payments
WHERE booking_id = ?
  AND payment_status = 'Paid'
""";

        String insertSql = """
        INSERT INTO room_service_orders
            (booking_id, service_id, quantity, order_date, order_status)
        VALUES (?, ?, ?, CURRENT_TIMESTAMP, 'Pending')
    """;

        try (Connection con = DatabaseConnection.getConnection()) {

            // Check whether the booking exists and is confirmed.
            try (PreparedStatement ps =
                         con.prepareStatement(bookingSql)) {

                ps.setInt(1, bookingId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || rs.getInt(1) == 0) {
                        throw new IllegalArgumentException(
                                "Booking not found or not confirmed."
                        );
                    }
                }
            }
            // Prevent room service orders after payment.
            try (PreparedStatement ps =
                         con.prepareStatement(paymentSql)) {

                ps.setInt(1, bookingId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        throw new IllegalArgumentException(
                                "Room service cannot be ordered after payment."
                        );
                    }
                }
            }

            // Check whether the selected service exists.
            try (PreparedStatement ps =
                         con.prepareStatement(serviceSql)) {

                ps.setInt(1, serviceId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException(
                                "Service not found."
                        );
                    }

                    double price = rs.getDouble("price");
                    double totalPrice = price * quantity;

                    System.out.println(
                            "Room service order total: $" + totalPrice
                    );
                }
            }

            // Save the order in the database.
            try (PreparedStatement ps =
                         con.prepareStatement(insertSql)) {

                ps.setInt(1, bookingId);
                ps.setInt(2, serviceId);
                ps.setInt(3, quantity);

                ps.executeUpdate();
            }
        }
    }

    public List<RoomServiceOrderInfo> getAllRoomServiceOrders()
            throws SQLException {

        String sql = """
        SELECT
            rso.order_id,
            rso.booking_id,
            rs.service_name,
            rso.quantity,
            (rs.price * rso.quantity) AS total_price,
            rso.order_date,
            rso.order_status
        FROM room_service_orders rso
        JOIN room_services rs
            ON rso.service_id = rs.service_id
        ORDER BY rso.order_date DESC
    """;

        List<RoomServiceOrderInfo> orders = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                RoomServiceOrderInfo order = new RoomServiceOrderInfo(
                        rs.getInt("order_id"),
                        rs.getInt("booking_id"),
                        rs.getString("service_name"),
                        rs.getInt("quantity"),
                        rs.getDouble("total_price"),
                        rs.getTimestamp("order_date"),
                        rs.getString("order_status")
                );

                orders.add(order);
            }
        }

        return orders;
    }

    public void updateRoomServiceOrderStatus(
            int orderId,
            String status) throws SQLException {

        if (!status.equals("Pending")
                && !status.equals("In Progress")
                && !status.equals("Completed")
                && !status.equals("Cancelled")) {

            throw new IllegalArgumentException(
                    "Invalid order status."
            );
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

            int rowsUpdated = ps.executeUpdate();

            if (rowsUpdated == 0) {
                throw new SQLException("Order not found.");
            }
        }
    }
    public List<BookingInfo> getAllBookings() throws SQLException {

        List<BookingInfo> bookings = new ArrayList<>();

        String sql = """
        SELECT
            b.booking_id,
            g.full_name,
            g.email,
            r.room_number,
            r.room_type,
            b.check_in,
            b.check_out,
            b.total_price,
            b.booking_status
        FROM bookings b
        JOIN guests g ON b.guest_id = g.guest_id
        JOIN rooms r ON b.room_id = r.room_id
        ORDER BY b.booking_id DESC
    """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                BookingInfo booking = new BookingInfo(
                        rs.getInt("booking_id"),
                        rs.getString("full_name"),
                        rs.getString("email"),
                        rs.getInt("room_number"),
                        rs.getString("room_type"),
                        rs.getDate("check_in").toLocalDate(),
                        rs.getDate("check_out").toLocalDate(),
                        rs.getDouble("total_price"),
                        rs.getString("booking_status")
                );

                bookings.add(booking);
            }
        }

        return bookings;
    }

    public Map<String, Long> getDashboardStatistics() throws SQLException {

        String sql = """
        SELECT
            (SELECT COUNT(*) FROM rooms) AS total_rooms,
            (SELECT COUNT(*) FROM bookings) AS total_bookings,
            (SELECT COUNT(*) FROM guests) AS total_guests,
            (SELECT COUNT(*) FROM payments
             WHERE payment_status = 'Pending') AS pending_payments
    """;

        Map<String, Long> statistics = new HashMap<>();

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                statistics.put("totalRooms", rs.getLong("total_rooms"));
                statistics.put("totalBookings", rs.getLong("total_bookings"));
                statistics.put("totalGuests", rs.getLong("total_guests"));
                statistics.put("pendingPayments", rs.getLong("pending_payments"));
            }
        }

        return statistics;
    }

    public List<BookingInfo> getRecentBookings() throws SQLException {

        List<BookingInfo> bookings = new ArrayList<>();

        String sql = """
        SELECT
            b.booking_id,
            g.full_name,
            g.email,
            r.room_number,
            r.room_type,
            b.check_in,
            b.check_out,
            b.total_price,
            b.booking_status
        FROM bookings b
        JOIN guests g ON b.guest_id = g.guest_id
        JOIN rooms r ON b.room_id = r.room_id
        ORDER BY b.booking_id DESC
        LIMIT 5
    """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                BookingInfo booking = new BookingInfo(
                        rs.getInt("booking_id"),
                        rs.getString("full_name"),
                        rs.getString("email"),
                        rs.getInt("room_number"),
                        rs.getString("room_type"),
                        rs.getDate("check_in").toLocalDate(),
                        rs.getDate("check_out").toLocalDate(),
                        rs.getDouble("total_price"),
                        rs.getString("booking_status")
                );

                bookings.add(booking);
            }
        }

        return bookings;
    }

    public Map<String, Long> getRoomStatusStatistics() throws SQLException {

        String sql = """
        SELECT room_status, COUNT(*) AS room_count
        FROM rooms
        GROUP BY room_status
    """;

        Map<String, Long> statistics = new HashMap<>();

        // Initialize all statuses, including those with zero rooms
        statistics.put("Clean", 0L);
        statistics.put("Dirty", 0L);
        statistics.put("Occupied", 0L);
        statistics.put("Maintenance", 0L);
        statistics.put("Temporarily Unavailable", 0L);

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                statistics.put(
                        rs.getString("room_status"),
                        rs.getLong("room_count")
                );
            }
        }

        return statistics;
    }

    public Map<String, Object> getFinancialStatistics() throws SQLException {

        String sql = """
        SELECT
            COALESCE(SUM(amount) FILTER (
                WHERE payment_status = 'Paid'
            ), 0) AS total_revenue,

            COUNT(*) FILTER (
                WHERE payment_status = 'Refunded'
            ) AS refunded_payments,

            COUNT(*) FILTER (
                WHERE payment_status = 'Failed'
            ) AS failed_payments

        FROM payments
    """;

        Map<String, Object> statistics = new HashMap<>();

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                statistics.put("totalRevenue", rs.getDouble("total_revenue"));
                statistics.put("refundedPayments", rs.getLong("refunded_payments"));
                statistics.put("failedPayments", rs.getLong("failed_payments"));
            }
        }

        return statistics;
    }
}

