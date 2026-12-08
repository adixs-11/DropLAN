package droplan.app.command;

import droplan.server.ChatRoom;
import droplan.server.Participant;

/**
 * Contract for server-side room commands executed on behalf of a connected participant.
 */
@FunctionalInterface
public interface RoomCommand {
    void execute(Participant sender, ChatRoom room);
}
