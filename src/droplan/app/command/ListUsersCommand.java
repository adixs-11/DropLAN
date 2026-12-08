package droplan.app.command;

import droplan.server.ChatRoom;
import droplan.server.Participant;

import java.util.List;

/**
 * Handles the /users command by listing participants currently connected to the room.
 */
public class ListUsersCommand implements RoomCommand {

    @Override
    public void execute(Participant sender, ChatRoom room) {
        if (sender == null || room == null) {
            return;
        }

        List<String> names = room.getParticipantNames();
        String response = names.isEmpty()
                ? "No participants are currently in the room."
                : "Participants (" + names.size() + "): " + String.join(", ", names);

        room.sendSystemMessage(sender, response);
    }
}
