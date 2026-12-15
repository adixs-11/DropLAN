package droplan.app.command;

import droplan.server.ChatRoom;
import droplan.server.Participant;

public final class HelpCommand implements RoomCommand {
    @Override
    public void execute(Participant sender, ChatRoom room) {
        room.sendSystemMessage(sender, "Available commands:");
        room.sendSystemMessage(sender, "  /help - Show available commands");
        room.sendSystemMessage(sender, "  /users - List participants in the room");
        room.sendSystemMessage(sender, "  /msg <name> <message> - Send a private message");
        room.sendSystemMessage(sender, "  /history - Show the 10 latest public messages");
        room.sendSystemMessage(sender, "  /quit - Leave the room");
    }
}
