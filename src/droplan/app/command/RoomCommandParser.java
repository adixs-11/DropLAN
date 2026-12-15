package droplan.app.command;

import droplan.database.ChatHistoryRepository;

import java.util.Locale;
import java.util.Optional;

public final class RoomCommandParser {
    private final ChatHistoryRepository historyRepository;

    public RoomCommandParser(ChatHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    public Optional<RoomCommand> parse(String rawText) {
        if (rawText == null) {
            return Optional.empty();
        }
        String text = rawText.trim();
        if (!text.startsWith("/")) {
            return Optional.empty();
        }

        int splitAt = firstWhitespace(text);
        String command = (splitAt < 0 ? text : text.substring(0, splitAt)).toLowerCase(Locale.ROOT);
        String rest = splitAt < 0 ? "" : text.substring(splitAt).trim();

        return switch (command) {
            case "/help" -> Optional.of(rest.isEmpty()
                    ? new HelpCommand()
                    : error("Usage: /help"));
            case "/users" -> Optional.of(rest.isEmpty()
                    ? new ListUsersCommand()
                    : error("Usage: /users"));
            case "/history" -> Optional.of(rest.isEmpty()
                    ? new HistoryCommand(historyRepository)
                    : error("Usage: /history"));
            case "/msg" -> Optional.of(parsePrivateMessage(rest));
            default -> Optional.of(error(
                    "Unknown command '" + command + "'. Type /help for available commands."));
        };
    }

    private RoomCommand parsePrivateMessage(String rest) {
        int splitAt = firstWhitespace(rest);
        if (splitAt < 0) {
            return error("Usage: /msg <name> <message>");
        }
        String target = rest.substring(0, splitAt).trim();
        String message = rest.substring(splitAt).trim();
        if (target.isEmpty() || message.isEmpty()) {
            return error("Usage: /msg <name> <message>");
        }
        return new PrivateMessageCommand(target, message);
    }

    private static RoomCommand error(String message) {
        return (sender, room) -> room.sendSystemMessage(sender, message);
    }

    private static int firstWhitespace(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.isWhitespace(text.charAt(i))) {
                return i;
            }
        }
        return -1;
    }
}
