package droplan.app.command;

import java.util.Locale;
import java.util.Optional;

/**
 * Recognizes and parses slash commands sent inside chat messages.
 * Plain chat messages return {@link Optional#empty()}.
 */
public class RoomCommandParser {

    public Optional<RoomCommand> parse(String rawText) {
        if (rawText == null) {
            return Optional.empty();
        }

        String trimmed = rawText.trim();
        if (!trimmed.startsWith("/")) {
            return Optional.empty();
        }

        int firstWhitespace = findFirstWhitespace(trimmed);
        String commandToken = (firstWhitespace == -1 ? trimmed : trimmed.substring(0, firstWhitespace))
                .toLowerCase(Locale.ROOT);
        String remainder = firstWhitespace == -1 ? "" : trimmed.substring(firstWhitespace).trim();

        return switch (commandToken) {
            case "/help" -> remainder.isEmpty()
                    ? Optional.of(new HelpCommand())
                    : Optional.of(systemError("Usage: /help"));
            case "/users" -> remainder.isEmpty()
                    ? Optional.of(new ListUsersCommand())
                    : Optional.of(systemError("Usage: /users"));
            case "/msg" -> Optional.of(parsePrivateMessage(remainder));
            default -> Optional.of(systemError(
                    "Unknown command '" + commandToken + "'. Type /help for available commands."));
        };
    }

    private RoomCommand parsePrivateMessage(String remainder) {
        if (remainder.isEmpty()) {
            return systemError("Usage: /msg <name> <message>");
        }

        int splitIndex = findFirstWhitespace(remainder);
        if (splitIndex == -1) {
            return systemError("Usage: /msg <name> <message>");
        }

        String targetName = remainder.substring(0, splitIndex).trim();
        String messageText = remainder.substring(splitIndex).trim();
        if (targetName.isEmpty() || messageText.isEmpty()) {
            return systemError("Usage: /msg <name> <message>");
        }

        return new PrivateMessageCommand(targetName, messageText);
    }

    private static RoomCommand systemError(String message) {
        return (sender, room) -> room.sendSystemMessage(sender, message);
    }

    private static int findFirstWhitespace(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (Character.isWhitespace(value.charAt(i))) {
                return i;
            }
        }
        return -1;
    }
}
