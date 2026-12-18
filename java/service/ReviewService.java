
package service;

import model.Review;
import database.DatabaseConnection;

import org.springframework.stereotype.Service;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReviewService {

    // Get all reviews for a particular room
    public List<Review> getReviewsByRoom(int roomId)
            throws SQLException {

        List<Review> reviews = new ArrayList<>();

        String sql = """
            SELECT
                rr.review_id,
                rr.booking_id,
                rr.room_id,
                g.full_name,
                rr.rating,
                rr.comment,
                rr.created_at
            FROM room_reviews rr
            JOIN guests g
                ON rr.guest_id = g.guest_id
            WHERE rr.room_id = ?
            ORDER BY rr.created_at DESC
            """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, roomId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {

                    int bookingIdValue = rs.getInt("booking_id");
                    Integer bookingId = rs.wasNull()
                            ? null : bookingIdValue;

                    Timestamp timestamp = rs.getTimestamp("created_at");

                    reviews.add(new Review(
                            rs.getInt("review_id"),
                            bookingId,
                            rs.getInt("room_id"),
                            rs.getString("full_name"),
                            rs.getInt("rating"),
                            rs.getString("comment"),
                            timestamp != null
                                    ? timestamp.toLocalDateTime()
                                    : null
                    ));
                }
            }
        }

        return reviews;
    }

    // Calculate average rating for a room
    public double getAverageRating(int roomId)
            throws SQLException {

        String sql = """
            SELECT AVG(rating)
            FROM room_reviews
            WHERE room_id = ?
            """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, roomId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble(1);
                }
            }
        }

        return 0.0;
    }

    // Count reviews for a room
    public int getReviewCount(int roomId)
            throws SQLException {

        String sql = """
            SELECT COUNT(*)
            FROM room_reviews
            WHERE room_id = ?
            """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, roomId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }

        return 0;
    }

    // Add review from an authenticated guest
    public void addReviewForAuthenticatedGuest(
            String email,
            int roomId,
            int rating,
            String comment) throws SQLException {

        validateReview(rating, comment);

        String sql = """
            SELECT
                g.guest_id,
                b.booking_id
            FROM guests g
            JOIN bookings b
                ON g.guest_id = b.guest_id
            WHERE LOWER(g.email) = LOWER(?)
              AND b.room_id = ?
              AND LOWER(b.booking_status) = 'confirmed'
            ORDER BY b.booking_id DESC
            LIMIT 1
            """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, email.trim());
            ps.setInt(2, roomId);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "You can only review a room you have booked."
                    );
                }

                int guestId = rs.getInt("guest_id");
                int bookingId = rs.getInt("booking_id");

                insertReview(
                        con,
                        guestId,
                        roomId,
                        bookingId,
                        rating,
                        comment
                );
            }
        }
    }

    // Add review from a guest without an account
    public void addVerifiedGuestReview(
            String email,
            String confirmationCode,
            int roomId,
            int rating,
            String comment) throws SQLException {

        validateReview(rating, comment);

        if (email == null || email.isBlank()
                || confirmationCode == null
                || confirmationCode.isBlank()) {

            throw new IllegalArgumentException(
                    "Please enter your email and confirmation code."
            );
        }

        String sql = """
            SELECT
                g.guest_id,
                b.booking_id
            FROM bookings b
            JOIN guests g
                ON b.guest_id = g.guest_id
            WHERE LOWER(g.email) = LOWER(?)
              AND b.confirmation_code = ?
              AND b.room_id = ?
              AND LOWER(b.booking_status) = 'confirmed'
            """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, email.trim());
            ps.setString(2, confirmationCode.trim());
            ps.setInt(3, roomId);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "No valid confirmed booking was found. "
                                    + "Please check your email and confirmation code."
                    );
                }

                int guestId = rs.getInt("guest_id");
                int bookingId = rs.getInt("booking_id");

                insertReview(
                        con,
                        guestId,
                        roomId,
                        bookingId,
                        rating,
                        comment
                );
            }
        }
    }

    // Validate review fields
    private void validateReview(int rating, String comment) {

        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException(
                    "Please select a rating between 1 and 5."
            );
        }

        if (comment == null || comment.isBlank()) {
            throw new IllegalArgumentException(
                    "Please write a comment."
            );
        }

        if (comment.trim().length() > 1000) {
            throw new IllegalArgumentException(
                    "The review cannot exceed 1000 characters."
            );
        }
    }

    // Insert review into the database
    private void insertReview(
            Connection con,
            int guestId,
            int roomId,
            Integer bookingId,
            int rating,
            String comment) throws SQLException {

        String sql = """
            INSERT INTO room_reviews
                (guest_id, room_id, booking_id, rating, comment)
            VALUES (?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, guestId);
            ps.setInt(2, roomId);

            if (bookingId == null) {
                ps.setNull(3, Types.INTEGER);
            } else {
                ps.setInt(3, bookingId);
            }

            ps.setInt(4, rating);
            ps.setString(5, comment.trim());

            ps.executeUpdate();
        }
    }
}
