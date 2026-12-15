package droplan.filetransfer;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.net.ServerSocket;
import java.io.IOException;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

public final class FileTransferServer {
    private final int port;
    private volatile boolean running;
    private ServerSocket serverSocket;
    private Thread acceptThread;
    private final Set<Socket> clientSockets = ConcurrentHashMap.newKeySet();
    private final Map<Socket, RegisteredClient> registeredClients = new ConcurrentHashMap<>();

    private record RegisteredClient(String name, DataOutputStream out) {

    }

    public FileTransferServer(int port) {
        this.port = port;
    }

    public void start() throws IOException{
        serverSocket = new ServerSocket(port);
        running = true;
        System.out.println("Bind on Port: "+port);
        acceptThread = new Thread(this::acceptClients, "file-transfer-accept");
        acceptThread.start();
    }

    public void acceptClients(){
        while(running){
            try{
                Socket clientSocket = serverSocket.accept();
                System.out.println(clientSocket.getRemoteSocketAddress());
                clientSockets.add(clientSocket);
                Thread handler = new Thread(() -> handleClient(clientSocket));
                handler.start();
            }catch (IOException e) {
                if (running) {
                    System.err.println("Error while accepting client: " + e.getMessage());
                }
                break;
            }
        }
    }

    private void handleClient(Socket socket){
        try (Socket clientSocket = socket;
             DataInputStream in = new DataInputStream(clientSocket.getInputStream());
             DataOutputStream out = new DataOutputStream(clientSocket.getOutputStream())){

            String action = in.readUTF();
            String name = in.readUTF();
            if (!action.equals("REGISTER") || name.isBlank()) {
                out.writeUTF("REJECTED");
                out.flush();
                return;
            }

            out.writeUTF("REGISTERED");
            out.flush();
            registeredClients.put(socket, new RegisteredClient(name, out));

            System.out.println("Registered file connection for " + name);

            while (true) {
                String command = in.readUTF();

                if ("FILE".equals(command)) {
                    receiveAndRelayFile(in, name, socket);
                } else {
                    throw new IOException("Unknown command: " + command);
                }
            }
        }catch (EOFException e) {
            System.out.println("File connection is closed.");
        } catch (IOException e) {
            if (running) {
                System.err.println("Connection error: " + e.getMessage());
            }
        }finally {
            registeredClients.remove(socket);
            clientSockets.remove(socket);
        }
    }

    private void receiveAndRelayFile(
            DataInputStream in, String sender, Socket senderSocket)
            throws IOException {

        String fileName = in.readUTF();
        long size = in.readLong();

        if (fileName.isBlank() || fileName.contains("/")
                || fileName.contains("\\")
                || fileName.equals(".") || fileName.equals("..")) {
            throw new IOException("Invalid filename");
        }

        if (size < 0 || size > 25L * 1024 * 1024) {
            throw new IOException("Invalid file size");
        }

        byte[] data = new byte[(int) size];
        in.readFully(data);

        for (Map.Entry<Socket, RegisteredClient> entry : registeredClients.entrySet()) {

            if (entry.getKey().equals(senderSocket)) {
                continue;
            }

            DataOutputStream target = entry.getValue().out();

            try {
                synchronized (target) {
                    target.writeUTF("FILE");
                    target.writeUTF(sender);
                    target.writeUTF(fileName);
                    target.writeLong(size);
                    target.write(data);
                    target.flush();
                }
            } catch (IOException e) {
                System.err.println("Could not relay file: " + e.getMessage());
                try {
                    entry.getKey().close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    public void stop(){
        running = false;
        try{
            if (serverSocket != null){
                serverSocket.close();
            }
            for (Socket clientSocket : clientSockets) {
                try {
                    clientSocket.close();
                } catch (IOException e) {
                    System.err.println("Error closing client connection: " + e.getMessage());
                }
            }
        }catch (IOException e) {
        System.err.println("Error closing file-transfer server: " + e.getMessage());
        }
    }
}
