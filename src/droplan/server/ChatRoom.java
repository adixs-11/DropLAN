package droplan.server;

import droplan.protocol.ChatMessage;
import droplan.protocol.MessageType;
import droplan.protocol.ProtocolCodec;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ChatRoom {
    private final Set<Participant> participants = ConcurrentHashMap.newKeySet();

    public void addParticipant(Participant participant) {
        participants.add(participant);
    }

    public void removeParticipant(Participant participant) {
        participants.remove(participant);
    }

    public List<String> getParticipantNames() {
        return participants.stream()
                .map(Participant::getName)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    public Optional<Participant> findParticipantByName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }

        Participant caseInsensitiveMatch = null;
        for (Participant participant : participants) {
            String participantName = participant.getName();
            if (participantName.equals(name)) {
                return Optional.of(participant);
            }
            if (caseInsensitiveMatch == null && participantName.equalsIgnoreCase(name)) {
                caseInsensitiveMatch = participant;
            }
        }
        return Optional.ofNullable(caseInsensitiveMatch);
    }

    public void broadcast(String message) {
        for (Participant participant : participants) {
            participant.getHandler().sendMessage(message);
        }
    }

    public void sendToParticipant(Participant recipient, ChatMessage message) {
        if (recipient == null || message == null) {
            return;
        }
        recipient.getHandler().sendMessage(ProtocolCodec.encode(message));
    }

    public void sendSystemMessage(Participant recipient, String text) {
        sendToParticipant(recipient, new ChatMessage(MessageType.CHAT, "SYSTEM", text));
    }
}
