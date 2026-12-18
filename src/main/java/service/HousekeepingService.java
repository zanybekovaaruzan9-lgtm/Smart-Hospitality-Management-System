package service;

import database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import observer.EventType;
import observer.SystemNotifications;

public class HousekeepingService {

    public void createTask(int roomId, String staffName, String description)
            throws SQLException {

        String insertTask = """
                INSERT INTO housekeeping_tasks
                (room_id, staff_name, task_description, task_status, task_date)
                VALUES (?, ?, ?, 'Pending', CURRENT_DATE)
                """;

        String updateRoom = """
                UPDATE rooms
                SET room_status = 'Dirty'
                WHERE room_id = ?
                AND room_status <> 'Maintenance'
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                // Create a new housekeeping task
                try (PreparedStatement statement =
                             connection.prepareStatement(insertTask)) {

                    statement.setInt(1, roomId);
                    statement.setString(2, staffName);
                    statement.setString(3, description);

                    statement.executeUpdate();
                }

                // Mark the room as Dirty
                try (PreparedStatement statement =
                             connection.prepareStatement(updateRoom)) {

                    statement.setInt(1, roomId);
                    statement.executeUpdate();
                }

                connection.commit();

                System.out.println("Housekeeping task created successfully.");

                SystemNotifications.notifyStaff(
                        EventType.HOUSEKEEPING_TASK_CREATED,
                        "A new housekeeping task was assigned to "
                                + staffName + " for room #" + roomId
                                + ". Description: " + description
                );

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void updateTaskStatus(int taskId, String status)
            throws SQLException {

        // Check whether the entered status is valid
        if (!status.equals("Pending")
                && !status.equals("In Progress")
                && !status.equals("Completed")) {

            System.out.println("Invalid task status.");
            return;
        }

        String findRoom = """
                SELECT room_id
                FROM housekeeping_tasks
                WHERE task_id = ?
                FOR UPDATE
                """;

        String updateTask = """
                UPDATE housekeeping_tasks
                SET task_status = ?
                WHERE task_id = ?
                """;

        String countActiveTasks = """
                SELECT COUNT(*)
                FROM housekeeping_tasks
                WHERE room_id = ?
                AND task_status IN ('Pending', 'In Progress')
                """;

        String updateRoom = """
                UPDATE rooms
                SET room_status = ?
                WHERE room_id = ?
                AND room_status <> 'Maintenance'
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                int roomId;

                // Find the room associated with this task
                try (PreparedStatement statement =
                             connection.prepareStatement(findRoom)) {

                    statement.setInt(1, taskId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            System.out.println("Housekeeping task not found.");
                            connection.rollback();
                            return;
                        }

                        roomId = resultSet.getInt("room_id");
                    }
                }

                // Update the housekeeping task status
                try (PreparedStatement statement =
                             connection.prepareStatement(updateTask)) {

                    statement.setString(1, status);
                    statement.setInt(2, taskId);

                    statement.executeUpdate();
                }

                // Count unfinished housekeeping tasks for this room
                int activeTasks;

                try (PreparedStatement statement =
                             connection.prepareStatement(countActiveTasks)) {

                    statement.setInt(1, roomId);

                    try (ResultSet resultSet = statement.executeQuery()) {
                        resultSet.next();
                        activeTasks = resultSet.getInt(1);
                    }
                }

                // Update the room status based on active tasks
                String roomStatus = activeTasks > 0 ? "Dirty" : "Clean";

                try (PreparedStatement statement =
                             connection.prepareStatement(updateRoom)) {

                    statement.setString(1, roomStatus);
                    statement.setInt(2, roomId);

                    statement.executeUpdate();
                }

                connection.commit();

                System.out.println("Housekeeping task status updated successfully.");

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public void showTasks() throws SQLException {

        String sql = """
                SELECT task_id, room_id, staff_name,
                       task_description, task_status, task_date
                FROM housekeeping_tasks
                ORDER BY task_id
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            System.out.println("\n--- Housekeeping Tasks ---");

            while (resultSet.next()) {

                System.out.println(
                        "Task ID: " + resultSet.getInt("task_id")
                                + " | Room ID: " + resultSet.getInt("room_id")
                                + " | Staff: " + resultSet.getString("staff_name")
                                + " | Description: " + resultSet.getString("task_description")
                                + " | Status: " + resultSet.getString("task_status")
                                + " | Date: " + resultSet.getDate("task_date")
                );
            }
        }
    }
}