package droplan.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class DatabaseManager {
    private static final String DATABASE_URL =
            System.getenv().getOrDefault(
                    "DROPLAN_DB_URL",
                    "jdbc:mysql://localhost:3306/droplan"
            );

    private static final String DATABASE_USER =
            System.getenv().getOrDefault("DROPLAN_DB_USER", "root");

    private static final String DATABASE_PASSWORD =
            System.getenv("DROPLAN_DB_PASSWORD");

    private DatabaseManager() {
    }

    public static Connection getConnection() throws SQLException {
        if (DATABASE_PASSWORD == null) {
            throw new SQLException(
                    "Set the DROPLAN_DB_PASSWORD environment variable for MySQL."
            );
        }

        return DriverManager.getConnection(
                DATABASE_URL,
                DATABASE_USER,
                DATABASE_PASSWORD
        );
    }

    public static void initialize() throws SQLException {
        String sql = """
                CREATE TABLE IF NOT EXISTS chat_messages (
                    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                    room_id VARCHAR(36) NOT NULL,
                    sender VARCHAR(100) NOT NULL,
                    message_text TEXT NOT NULL,
                    sent_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_chat_room_id (room_id, id)
                )
                """;

        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }
}