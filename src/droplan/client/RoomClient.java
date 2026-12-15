package droplan.client;

import droplan.filetransfer.FileTransferClient;
import droplan.protocol.ChatMessage;
import droplan.protocol.MessageType;
import droplan.protocol.ProtocolCodec;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.file.Path;
import java.util.Scanner;

public final class RoomClient {

    public void start(String host, int port, Scanner input) {
        FileTransferClient fileClient = new FileTransferClient();

        try (Socket clientSocket = new Socket(host, port);
             PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(clientSocket.getInputStream()))) {

            System.out.println("Connected to server at " + host + ":" + port);
            System.out.print("Your name: ");

            if (!input.hasNextLine()) {
                return;
            }

            String name = input.nextLine().trim();
            if (name.isBlank()) {
                name = "Guest";
            }

            if (!fileClient.connect(host, 5051, name)) {
                System.err.println("File registration was rejected.");
                return;
            }

            Thread receiver = new Thread(new ClientReceiver(in), "client-receiver");
            receiver.start();

            out.println(ProtocolCodec.encode(
                    new ChatMessage(MessageType.JOIN, name, "")));

            while (input.hasNextLine()) {
                String text = input.nextLine();

                if (text.trim().equalsIgnoreCase("/quit")) {
                    break;
                }

                if (text.startsWith("/send ")) {
                    try {
                        Path path = Path.of(text.substring(6).trim());
                        fileClient.sendFile(path);
                        System.out.println("File sent to the server.");
                    } catch (IOException | IllegalArgumentException e) {
                        System.err.println("File send failed: " + e.getMessage());
                    }
                    continue;
                }

                if (!text.isBlank()) {
                    out.println(ProtocolCodec.encode(
                            new ChatMessage(MessageType.CHAT, name, text)));
                }
            }

            // Both /quit and the end of console input leave the room.
            out.println(ProtocolCodec.encode(
                    new ChatMessage(MessageType.QUIT, name, "")));

            try {
                receiver.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Connection error: " + e.getMessage());
        } finally {
            try {
                fileClient.close();
            } catch (IOException e) {
                System.err.println("Could not close file connection: " + e.getMessage());
            }
        }
    }
}