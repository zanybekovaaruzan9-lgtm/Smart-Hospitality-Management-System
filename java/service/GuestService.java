
package service;

import database.DatabaseConnection;
import org.springframework.stereotype.Service;

import java.sql.*;

import model.LoyaltyInfo;
import java.util.ArrayList;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;

@Service
public class GuestService {
    private final PasswordEncoder passwordEncoder;

    public GuestService(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    public int findOrCreateGuest(String fullName, String email, String phone)
            throws SQLException {

        String findSql = """
        SELECT guest_id
        FROM guests
        WHERE LOWER(email) = LOWER(?)
    """;

        String insertGuestSql = """
        INSERT INTO guests (full_name, email, phone)
        VALUES (?, ?, ?)
        RETURNING guest_id
    """;

        String loyaltySql = """
        INSERT INTO loyalty_accounts
            (guest_id, points, membership_level)
        VALUES (?, 0, 'Basic')
        ON CONFLICT (guest_id) DO NOTHING
    """;

        try (Connection con = DatabaseConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                int guestId;

                // Check whether guest already exists
                try (PreparedStatement ps = con.prepareStatement(findSql)) {
                    ps.setString(1, email);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            guestId = rs.getInt("guest_id");
                        } else {
                            // Create new guest
                            try (PreparedStatement insert =
                                         con.prepareStatement(insertGuestSql)) {

                                insert.setString(1, fullName);
                                insert.setString(2, email);
                                insert.setString(3, phone);

                                try (ResultSet rs2 = insert.executeQuery()) {
                                    rs2.next();
                                    guestId = rs2.getInt("guest_id");
                                }
                            }
                        }
                    }
                }

                // Create loyalty account if it does not exist
                try (PreparedStatement ps = con.prepareStatement(loyaltySql)) {
                    ps.setInt(1, guestId);
                    ps.executeUpdate();
                }

                con.commit();
                return guestId;

            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    public int findOrCreateGuest(
            String fullName,
            String email,
            String phone,
            String password) throws SQLException {

        String findSql = """
        SELECT guest_id
        FROM guests
        WHERE LOWER(email) = LOWER(?)
    """;

        String insertGuestSql = """
        INSERT INTO guests (full_name, email, phone)
        VALUES (?, ?, ?)
        RETURNING guest_id
    """;

        String loyaltySql = """
        INSERT INTO loyalty_accounts
            (guest_id, points, membership_level)
        VALUES (?, 0, 'Basic')
        ON CONFLICT (guest_id) DO NOTHING
    """;

        String accountSql = """
        INSERT INTO guest_accounts (guest_id, password_hash)
        VALUES (?, ?)
    """;

        try (Connection con = DatabaseConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                int guestId;
                boolean isNewGuest = false;

                // Check whether guest already exists
                try (PreparedStatement ps = con.prepareStatement(findSql)) {
                    ps.setString(1, email);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            guestId = rs.getInt("guest_id");
                        } else {
                            // Create new guest
                            try (PreparedStatement insert =
                                         con.prepareStatement(insertGuestSql)) {

                                insert.setString(1, fullName);
                                insert.setString(2, email);
                                insert.setString(3, phone);

                                try (ResultSet rs2 = insert.executeQuery()) {
                                    rs2.next();
                                    guestId = rs2.getInt("guest_id");
                                }
                            }

                            isNewGuest = true;
                        }
                    }
                }

                // Create loyalty account if necessary
                try (PreparedStatement ps = con.prepareStatement(loyaltySql)) {
                    ps.setInt(1, guestId);
                    ps.executeUpdate();
                }

                // Create login account only for a new guest
                if (isNewGuest && password != null && !password.isBlank()) {

                    String passwordHash = passwordEncoder.encode(password);

                    try (PreparedStatement ps =
                                 con.prepareStatement(accountSql)) {

                        ps.setInt(1, guestId);
                        ps.setString(2, passwordHash);
                        ps.executeUpdate();
                    }
                }

                con.commit();
                return guestId;

            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // Get all loyalty accounts for the admin website
    public List<LoyaltyInfo> getAllLoyaltyAccounts() throws SQLException {

        String sql = """
        SELECT g.guest_id, g.full_name,
               la.points, la.membership_level
        FROM guests g
        JOIN loyalty_accounts la
            ON g.guest_id = la.guest_id
        ORDER BY la.points DESC
    """;

        List<LoyaltyInfo> accounts = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                LoyaltyInfo account = new LoyaltyInfo(
                        rs.getInt("guest_id"),
                        rs.getString("full_name"),
                        rs.getInt("points"),
                        rs.getString("membership_level")
                );

                accounts.add(account);
            }
        }

        return accounts;
    }
    public boolean guestEmailExists(String email) throws SQLException {
        String sql = """
            SELECT 1
            FROM guests
            WHERE LOWER(email) = LOWER(?)
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

}

