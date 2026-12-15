package droplan.server;

import droplan.database.ChatHistoryRepository;
import droplan.protocol.ChatMessage;
import droplan.protocol.MessageType;
import droplan.protocol.ProtocolCodec;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ChatRoom {
    private final String roomId = UUID.randomUUID().toString();
    private final Set<Participant> participants = ConcurrentHashMap.newKeySet();

    public String getRoomId() {
        return roomId;
    }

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
        return participants.stream()
                .filter(p -> p.getName().equalsIgnoreCase(name))
                .findFirst();
    }

    public void broadcast(String encodedMessage) {
        for (Participant participant : participants) {
            participant.getHandler().sendMessage(encodedMessage);
        }
    }

    public void broadcast(ChatMessage message) {
        broadcast(ProtocolCodec.encode(message));
    }

    public void sendToParticipant(Participant recipient, ChatMessage message) {
        if (recipient != null && message != null) {
            recipient.getHandler().sendMessage(ProtocolCodec.encode(message));
        }
    }

    public void sendSystemMessage(Participant recipient, String text) {
        sendToParticipant(recipient, new ChatMessage(MessageType.CHAT, "SYSTEM", text));
    }

    public void closeParticipants() {
        for (Participant participant : participants) {
            participant.getHandler().closeConnection();
        }
    }
}
