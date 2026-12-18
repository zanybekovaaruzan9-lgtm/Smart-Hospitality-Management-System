package service;

import database.DatabaseConnection;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AccountService {

    public Map<String, Object> getGuestProfile(String email)
            throws SQLException {

        String sql = """
                SELECT guest_id, full_name, email, phone
                FROM guests
                WHERE LOWER(email) = LOWER(?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    Map<String, Object> guest = new HashMap<>();

                    guest.put("guest_id", resultSet.getInt("guest_id"));
                    guest.put("full_name", resultSet.getString("full_name"));
                    guest.put("email", resultSet.getString("email"));
                    guest.put("phone", resultSet.getString("phone"));

                    return guest;
                }
            }
        }

        return null;
    }

    public Map<String, Object> getLoyaltyInfo(int guestId)
            throws SQLException {

        String sql = """
                SELECT points, membership_level
                FROM loyalty_accounts
                WHERE guest_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, guestId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    Map<String, Object> loyalty = new HashMap<>();

                    loyalty.put("points", resultSet.getInt("points"));
                    loyalty.put("membership_level",
                            resultSet.getString("membership_level"));

                    return loyalty;
                }
            }
        }

        return null;
    }

    public List<Map<String, Object>> getGuestBookings(int guestId)
            throws SQLException {

        String sql = """
            SELECT b.booking_id,
                   b.room_id,
                   r.room_number,
                   r.room_type,
                   b.check_in,
                   b.check_out,
                   b.total_price,
                   b.booking_status,
                   b.confirmation_code
            FROM bookings b
            JOIN rooms r ON b.room_id = r.room_id
            WHERE b.guest_id = ?
            ORDER BY b.check_in DESC
            """;

        List<Map<String, Object>> bookings = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, guestId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    Map<String, Object> booking = new HashMap<>();

                    booking.put("booking_id",
                            resultSet.getInt("booking_id"));
                    booking.put("room_id",
                            resultSet.getInt("room_id"));
                    booking.put("room_number",
                            resultSet.getString("room_number"));
                    booking.put("room_type",
                            resultSet.getString("room_type"));
                    booking.put("check_in",
                            resultSet.getDate("check_in"));
                    booking.put("check_out",
                            resultSet.getDate("check_out"));
                    booking.put("total_price",
                            resultSet.getBigDecimal("total_price"));
                    booking.put("booking_status",
                            resultSet.getString("booking_status"));
                    booking.put("confirmation_code",
                            resultSet.getString("confirmation_code"));

                    bookings.add(booking);
                }
            }
        }

        return bookings;
    }

    public List<Map<String, Object>> getGuestReviews(int guestId)
            throws SQLException {

        String sql = """
                SELECT r.review_id, r.booking_id, r.rating,
                       r.comment, r.created_at
                FROM room_reviews r
                JOIN bookings b ON r.booking_id = b.booking_id
                WHERE b.guest_id = ?
                ORDER BY r.created_at DESC
                """;

        List<Map<String, Object>> reviews = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, guestId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    Map<String, Object> review = new HashMap<>();

                    review.put("review_id",
                            resultSet.getInt("review_id"));
                    review.put("booking_id",
                            resultSet.getInt("booking_id"));
                    review.put("rating",
                            resultSet.getInt("rating"));
                    review.put("comment",
                            resultSet.getString("comment"));
                    review.put("created_at",
                            resultSet.getTimestamp("created_at"));

                    reviews.add(review);
                }
            }
        }

        return reviews;
    }
}