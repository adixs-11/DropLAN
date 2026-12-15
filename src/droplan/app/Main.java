package droplan.app;

import droplan.client.RoomClient;
import droplan.server.RoomServer;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Scanner;

public final class Main {

    public static void main(String[] args) {
        ConsoleMenu menu = new ConsoleMenu();
        RoomClient client = new RoomClient();

        try (Scanner input = new Scanner(System.in)) {
            while (true) {
                ConsoleMenu.Choice choice = menu.promptChoice(input);
                switch (choice) {
                    case CREATE_ROOM -> createRoom(menu, client, input);
                    case JOIN_ROOM -> {
                        String host = menu.promptHost(input);
                        int port = menu.promptPort(input);
                        client.start(host, port, input);
                    }
                    case EXIT -> {
                        System.out.println("Goodbye!");
                        return;
                    }
                }
            }
        }
    }

    private static void createRoom(ConsoleMenu menu, RoomClient client, Scanner input) {
        int port = menu.promptPort(input);
        try (RoomServer server = new RoomServer()) {
            server.start(port);
            // The host joins through the same client path as everyone else.
            client.start("localhost", port, input);
        } catch (IOException e) {
            System.err.println("Could not start the server: " + e.getMessage());
        } catch (SQLException e) {
            System.err.println("Could not initialize chat history: " + e.getMessage());
        }
    }
}
