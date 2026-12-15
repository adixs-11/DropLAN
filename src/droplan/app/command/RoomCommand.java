package droplan.app.command;

import droplan.server.ChatRoom;
import droplan.server.Participant;

@FunctionalInterface
public interface RoomCommand {
    void execute(Participant sender, ChatRoom room);
}
