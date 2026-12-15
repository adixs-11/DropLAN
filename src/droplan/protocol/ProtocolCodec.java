package droplan.protocol;

/** Encodes protocol messages as one line of text for the TCP connection. */
public final class ProtocolCodec {
    private static final String DELIMITER = "|";

    private ProtocolCodec() {
    }

    public static String encode(ChatMessage message) {
        if (message == null) {
            throw new IllegalArgumentException("message is required");
        }
        if (message.getSender().contains(DELIMITER)) {
            throw new IllegalArgumentException("sender cannot contain '|'");
        }
        if (containsLineBreak(message.getSender()) || containsLineBreak(message.getText())) {
            throw new IllegalArgumentException("messages must fit on one line");
        }
        return message.getType().name() + DELIMITER
                + message.getSender() + DELIMITER
                + message.getText();
    }

    public static ChatMessage decode(String line) {
        if (line == null || line.isBlank()) {
            throw new IllegalArgumentException("line is required");
        }
        String[] parts = line.split("\\|", 3);
        if (parts.length != 3) {
            throw new IllegalArgumentException("message must contain type, sender, and text");
        }
        MessageType type;
        try {
            type = MessageType.valueOf(parts[0]);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown message type: " + parts[0], e);
        }
        return new ChatMessage(type, parts[1], parts[2]);
    }

    private static boolean containsLineBreak(String value) {
        return value.contains("\n") || value.contains("\r");
    }
}
