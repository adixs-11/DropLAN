package droplan.server;

import droplan.app.command.RoomCommand;
import droplan.app.command.RoomCommandParser;
import droplan.database.ChatHistoryRepository;
import droplan.protocol.ChatMessage;
import droplan.protocol.MessageType;
import droplan.protocol.ProtocolCodec;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.sql.SQLException;
import java.util.Optional;

/** Reads messages and commands from one client connection. */
public final class ClientHandler implements Runnable {
    private final Socket socket;
    private final ChatRoom room;
    private final ChatHistoryRepository historyRepository;
    private final RoomCommandParser commandParser;
    private volatile PrintWriter clientOut;

    public ClientHandler(Socket socket, ChatRoom room, ChatHistoryRepository historyRepository) {
        this.socket = socket;
        this.room = room;
        this.historyRepository = historyRepository;
        this.commandParser = new RoomCommandParser(historyRepository);
    }

    @Override
    public void run() {
        Participant participant = null;
        try (Socket clientSocket = socket;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(clientSocket.getInputStream()));
             PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true)) {

            clientOut = out;
            System.out.println("Client connected: " + clientSocket.getRemoteSocketAddress());

            String joinLine = in.readLine();
            if (joinLine == null) {
                return;
            }
            ChatMessage joinMessage = ProtocolCodec.decode(joinLine);
            if (joinMessage.getType() != MessageType.JOIN) {
                return;
            }

            String participantName = joinMessage.getSender();
            participant = new Participant(participantName, this);
            room.addParticipant(participant);
            room.broadcast(new ChatMessage(MessageType.JOIN, participantName, ""));

            String line;
            while ((line = in.readLine()) != null) {
                ChatMessage incoming = ProtocolCodec.decode(line);
                if (incoming.getType() == MessageType.QUIT) {
                    out.println(ProtocolCodec.encode(
                            new ChatMessage(MessageType.LEAVE, "SYSTEM", "Disconnecting...")));
                    break;
                }
                if (incoming.getType() != MessageType.CHAT) {
                    continue;
                }

                Optional<RoomCommand> command = commandParser.parse(incoming.getText());
                if (command.isPresent()) {
                    command.get().execute(participant, room);
                } else {
                    saveAndBroadcast(participantName, incoming.getText(), participant);
                }
            }
        } catch (IOException e) {
            System.err.println("Communication ended: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.err.println("Invalid protocol message: " + e.getMessage());
        } finally {
            clientOut = null;
            if (participant != null) {
                room.removeParticipant(participant);
                room.broadcast(new ChatMessage(MessageType.LEAVE, participant.getName(), ""));
            }
            System.out.println("Client connection closed.");
        }
    }

    private void saveAndBroadcast(String sender, String text, Participant participant) {
        try {
            historyRepository.saveMessage(room.getRoomId(), sender, text);
        } catch (SQLException e) {
            System.err.println("Could not save chat message: " + e.getMessage());
            room.sendSystemMessage(participant, "Message sent, but it could not be saved to history.");
        }
        room.broadcast(ProtocolCodec.encode(new ChatMessage(MessageType.CHAT, sender, text)));
    }

    public synchronized void sendMessage(String message) {
        if (clientOut != null) {
            clientOut.println(message);
        }
    }

    public void closeConnection() {
        try {
            socket.close();
        } catch (IOException ignored) {
            // The socket may already have closed after /quit.
        }
    }
}
