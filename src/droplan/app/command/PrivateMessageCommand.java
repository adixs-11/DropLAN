package droplan.app.command;

import droplan.protocol.ChatMessage;
import droplan.protocol.MessageType;
import droplan.server.ChatRoom;
import droplan.server.Participant;

import java.util.Optional;

/**
 * Handles the /msg command by delivering a private message from the server-verified sender
 * to a single target participant.
 */
public class PrivateMessageCommand implements RoomCommand {
    private final String targetName;
    private final String messageText;

    public PrivateMessageCommand(String targetName, String messageText) {
        if (targetName == null || targetName.isBlank()) {
            throw new IllegalArgumentException("targetName is required");
        }
        if (messageText == null || messageText.isBlank()) {
            throw new IllegalArgumentException("messageText is required");
        }
        this.targetName = targetName;
        this.messageText = messageText;
    }

    @Override
    public void execute(Participant sender, ChatRoom room) {
        if (sender == null || room == null) {
            return;
        }

        Optional<Participant> recipientOpt = room.findParticipantByName(targetName);
        if (recipientOpt.isEmpty()) {
            room.sendSystemMessage(
                    sender,
                    "User '" + targetName + "' is not in the room. Type /users to see who is connected."
            );
            return;
        }

        Participant recipient = recipientOpt.get();
        if (recipient == sender) {
            room.sendSystemMessage(sender, "You cannot send a private message to yourself.");
            return;
        }

        room.sendToParticipant(
                recipient,
                new ChatMessage(MessageType.CHAT, sender.getName(), "[Private] " + messageText)
        );
        room.sendSystemMessage(
                sender,
                "[Private to " + recipient.getName() + "] " + messageText
        );
    }
}
