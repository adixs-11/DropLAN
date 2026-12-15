package droplan.server;

import droplan.database.ChatHistoryRepository;
import droplan.database.DatabaseManager;
import droplan.filetransfer.FileTransferServer;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;

public final class RoomServer implements AutoCloseable {
    private volatile boolean running;
    private ServerSocket serverSocket;
    private ChatRoom room;
    private Thread acceptThread;
    private ChatHistoryRepository historyRepository;
    private FileTransferServer fileTransferServer;

    public void start(int port) throws IOException, SQLException {
        DatabaseManager.initialize();
        ServerSocket listener = new ServerSocket(port);
        ChatRoom hostedRoom = new ChatRoom();

        serverSocket = listener;
        room = hostedRoom;
        historyRepository = new ChatHistoryRepository();
        running = true;

        fileTransferServer = new FileTransferServer(5051);
        fileTransferServer.start();

        System.out.println("Room server listening on port " + port);
        System.out.println("Waiting for clients...");

        acceptThread = new Thread(() -> acceptClients(listener, hostedRoom), "room-accept-loop");
        acceptThread.start();
    }

    private void acceptClients(ServerSocket listener, ChatRoom hostedRoom) {
        while (running) {
            try {
                Socket client = listener.accept();
                System.out.println("Accepted: " + client.getRemoteSocketAddress());
                Thread handler = new Thread(
                        new ClientHandler(client, hostedRoom, historyRepository),
                        "client-handler-" + client.getPort());
                handler.start();
            } catch (IOException e) {
                if (running) {
                    System.err.println("Server stopped accepting clients: " + e.getMessage());
                }
                break;
            }
        }
    }

    @Override
    public void close() {
        running = false;
        ServerSocket listener = serverSocket;
        if (listener != null) {
            try {
                listener.close();
            } catch (IOException e) {
                System.err.println("Could not close server socket: " + e.getMessage());
            }
        }

        ChatRoom currentRoom = room;
        if (currentRoom != null) {
            currentRoom.closeParticipants();
        }

        if (fileTransferServer != null) {
            fileTransferServer.stop();
        }

        Thread thread = acceptThread;
        if (thread != null && thread != Thread.currentThread()) {
            try {
                thread.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
