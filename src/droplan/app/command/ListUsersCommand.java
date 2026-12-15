package droplan.app.command;

import droplan.server.ChatRoom;
import droplan.server.Participant;

import java.util.List;

public final class ListUsersCommand implements RoomCommand {
    @Override
    public void execute(Participant sender, ChatRoom room) {
        List<String> names = room.getParticipantNames();
        String response = names.isEmpty()
                ? "No participants are currently in the room."
                : "Participants (" + names.size() + "): " + String.join(", ", names);
        room.sendSystemMessage(sender, response);
    }
}
