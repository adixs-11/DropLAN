package droplan.app.command;

import droplan.protocol.ChatMessage;
import droplan.protocol.MessageType;
import droplan.server.ChatRoom;
import droplan.server.Participant;

import java.util.Optional;

public final class PrivateMessageCommand implements RoomCommand {
    private final String targetName;
    private final String messageText;

    public PrivateMessageCommand(String targetName, String messageText) {
        this.targetName = targetName;
        this.messageText = messageText;
    }

    @Override
    public void execute(Participant sender, ChatRoom room) {
        Optional<Participant> targetResult = room.findParticipantByName(targetName);
        if (targetResult.isEmpty()) {
            room.sendSystemMessage(sender,
                    "User '" + targetName + "' isn't in the room. Type /users to see who's online.");
            return;
        }

        Participant target = targetResult.get();
        if (target == sender) {
            room.sendSystemMessage(sender, "You cannot send a private message to yourself.");
            return;
        }

        room.sendToParticipant(target,
                new ChatMessage(MessageType.CHAT, sender.getName(), "[Private] " + messageText));
        room.sendSystemMessage(sender,
                "[Private to " + target.getName() + "] " + messageText);
    }
}
