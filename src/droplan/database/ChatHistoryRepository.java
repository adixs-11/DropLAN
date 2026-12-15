package droplan.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Performs the two database operations needed by chat history. */
public final class ChatHistoryRepository {

    public void saveMessage(String roomId, String sender, String text) throws SQLException {
        if (roomId == null || roomId.isBlank()
                || sender == null || sender.isBlank()
                || text == null || text.isBlank()) {
            throw new IllegalArgumentException("roomId, sender, and text are required");
        }

        String sql = "INSERT INTO chat_messages (room_id, sender, message_text) VALUES (?, ?, ?)";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, roomId);
            statement.setString(2, sender);
            statement.setString(3, text);
            statement.executeUpdate();
        }
    }

    /** Returns up to {@code limit} messages in chronological display order. */
    public List<String> getRecentMessages(String roomId, int limit) throws SQLException {
        if (roomId == null || roomId.isBlank()) {
            throw new IllegalArgumentException("roomId is required");
        }
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be at least 1");
        }

        String sql = """
                SELECT sender, message_text, sent_at
                FROM (
                    SELECT id, sender, message_text, sent_at
                    FROM chat_messages
                    WHERE room_id = ?
                    ORDER BY id DESC
                    LIMIT ?
                ) AS recent_messages
                ORDER BY id ASC
                """;

        List<String> messages = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, roomId);
            statement.setInt(2, limit);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    messages.add("[" + results.getString("sent_at") + "] "
                            + results.getString("sender") + ": "
                            + results.getString("message_text"));
                }
            }
        }
        return messages;
    }
}
