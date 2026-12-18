
package service;

import database.DatabaseConnection;

import java.sql.*;

public class LoyaltyService {

    public void addPoints(int guestId, double paymentAmount)
            throws SQLException {

        int points = (int) (paymentAmount / 10);

        String sql = """
            UPDATE loyalty_accounts
            SET points = points + ?,
                membership_level =
                    CASE
                        WHEN points + ? >= 500 THEN 'Gold'
                        WHEN points + ? >= 100 THEN 'Silver'
                        ELSE 'Basic'
                    END
            WHERE guest_id = ?
        """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, points);
            ps.setInt(2, points);
            ps.setInt(3, points);
            ps.setInt(4, guestId);

            int rows = ps.executeUpdate();

            if (rows > 0) {
                System.out.println(points + " loyalty points added.");
            } else {
                System.out.println("Loyalty account not found.");
            }
        }
    }

    public void showPoints(int guestId) throws SQLException {

        String sql = """
            SELECT g.full_name, l.points, l.membership_level
            FROM loyalty_accounts l
            JOIN guests g ON l.guest_id = g.guest_id
            WHERE l.guest_id = ?
        """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, guestId);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                System.out.println("Guest: " + rs.getString("full_name"));
                System.out.println("Points: " + rs.getInt("points"));
                System.out.println("Level: " +
                        rs.getString("membership_level"));
            } else {
                System.out.println("Guest loyalty account not found.");
            }
        }
    }
}

