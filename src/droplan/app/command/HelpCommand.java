package droplan.app.command;

import droplan.server.ChatRoom;
import droplan.server.Participant;

/**
 * Handles the /help command by sending supported command usage to the requesting participant.
 */
public class HelpCommand implements RoomCommand {
    private static final String[] HELP_LINES = {
            "Available commands:",
            "  /help - Show available commands and usage",
            "  /users - List participants currently in the room",
            "  /msg <name> <message> - Send a private message to a participant",
            "  /quit - Leave the room"
    };

    @Override
    public void execute(Participant sender, ChatRoom room) {
        if (sender == null || room == null) {
            return;
        }
        // ProtocolCodec requires single-line messages, so each help line is sent separately.
        for (String line : HELP_LINES) {
            room.sendSystemMessage(sender, line);
        }
    }
}
