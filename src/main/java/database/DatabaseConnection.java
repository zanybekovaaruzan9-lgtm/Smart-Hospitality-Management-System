
package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String URL =
            System.getenv().getOrDefault(
                    "SHMS_DB_URL",
                    "jdbc:postgresql://localhost:5432/shms_database"
            );

    private static final String USER =
            System.getenv().getOrDefault(
                    "SHMS_DB_USERNAME",
                    "postgres"
            );

    private static final String PASSWORD =
            System.getenv("SHMS_DB_PASSWORD");

    public static Connection getConnection() throws SQLException {

        if (PASSWORD == null || PASSWORD.isBlank()) {
            throw new SQLException(
                    "Database password is not configured."
            );
        }

        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}

