package droplan.app.command;

import droplan.database.ChatHistoryRepository;
import droplan.server.ChatRoom;
import droplan.server.Participant;

import java.sql.SQLException;
import java.util.List;

public final class HistoryCommand implements RoomCommand {
    private final ChatHistoryRepository historyRepository;

    public HistoryCommand(ChatHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @Override
    public void execute(Participant sender, ChatRoom room) {
        try {
            List<String> messages = historyRepository.getRecentMessages(room.getRoomId(), 10);
            if (messages.isEmpty()) {
                room.sendSystemMessage(sender, "No public messages have been saved for this room yet.");
                return;
            }
            room.sendSystemMessage(sender, "Recent public messages:");
            for (String message : messages) {
                room.sendSystemMessage(sender, message);
            }
        } catch (SQLException e) {
            System.err.println("Could not read chat history: " + e.getMessage());
            room.sendSystemMessage(sender, "Chat history is temporarily unavailable.");
        }
    }
}
