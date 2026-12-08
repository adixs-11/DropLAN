package droplan.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class RoomServer {

    public static void main(String[] args) {
        RoomServer roomServer = new RoomServer();
        try {
            roomServer.start(5050);
        } catch (IOException e) {
            System.err.println("Could not start server: " + e.getMessage());
        }
    }

    public void start(int port) throws IOException {
        ServerSocket serverSocket = new ServerSocket(port);
        ChatRoom room = new ChatRoom();

        System.out.println("Room server listening on port " + port);
        System.out.println("Waiting for clients...");

        Thread acceptThread = new Thread(
                () -> acceptClients(serverSocket, room),
                "room-accept-loop"
        );

        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    private void acceptClients(ServerSocket serverSocket, ChatRoom room) {
        while (!serverSocket.isClosed()) {
            try {
                // Waits here until a client connects.
                Socket client = serverSocket.accept();
                System.out.println("Accepted: " + client.getRemoteSocketAddress());

                // Each client gets its own handler thread.
                Thread clientHandler = new Thread(new ClientHandler(client, room));
                clientHandler.start();

            } catch (IOException e) {
                System.err.println("Error accepting a client: " + e.getMessage());
                break;
            }
        }
    }
}