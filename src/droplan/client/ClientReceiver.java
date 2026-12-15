package droplan.client;

import droplan.protocol.ChatMessage;
import droplan.protocol.ProtocolCodec;

import java.io.BufferedReader;
import java.io.IOException;

public final class ClientReceiver implements Runnable {
    private final BufferedReader input;

    public ClientReceiver(BufferedReader input) {
        this.input = input;
    }

    @Override
    public void run() {
        try {
            String line;
            while ((line = input.readLine()) != null) {
                try {
                    ChatMessage message = ProtocolCodec.decode(line);
                    System.out.println(message);
                } catch (IllegalArgumentException e) {
                    System.err.println("Invalid message from server: " + e.getMessage());
                }
            }
            System.out.println("Disconnected from server.");
        } catch (IOException e) {
            System.err.println("Connection ended: " + e.getMessage());
        }
    }
}
