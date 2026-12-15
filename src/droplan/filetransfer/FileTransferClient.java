package droplan.filetransfer;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.io.InputStream;
import java.io.EOFException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

public class FileTransferClient {
    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;

    public boolean connect(String host, int port, String name) throws IOException {
        socket = new Socket(host, port);
        in = new DataInputStream(socket.getInputStream());
        out = new DataOutputStream(socket.getOutputStream());

        out.writeUTF("REGISTER");
        out.writeUTF(name);
        out.flush();

        String response = in.readUTF(); // read the server's acknowledgement
        if (!"REGISTERED".equals(response)) {
            socket.close();
            return false;
        }
        Thread receiver = new Thread(this::receiveFiles, "file-receiver");
        receiver.start();
        return true;
    }

    public void sendFile(Path path) throws IOException {
        if (!Files.isRegularFile(path)) {
            throw new IOException("File not found: " + path);
        }

        long size = Files.size(path);

        if (size > 25L * 1024 * 1024) {
            throw new IOException("File exceeds 25 MB.");
        }

        try (InputStream source = Files.newInputStream(path)) {
            synchronized (out) {
                try {
                    out.writeUTF("FILE");
                    out.writeUTF(path.getFileName().toString());
                    out.writeLong(size);

                    byte[] buffer = new byte[8192];
                    long remaining = size;

                    while (remaining > 0) {
                        int count = source.read(
                                buffer, 0, (int) Math.min(buffer.length, remaining));

                        if (count == -1) {
                            throw new EOFException("File changed during sending.");
                        }

                        out.write(buffer, 0, count);
                        remaining -= count;
                    }

                    out.flush();
                } catch (IOException e) {
                    close();
                    throw e;
                }
            }
        }
    }

    private void receiveFiles() {
        try {
            Path folder = Path.of("received-files");
            Files.createDirectories(folder);

            while (true) {
                String command = in.readUTF();

                if (!"FILE".equals(command)) {
                    throw new IOException("Unknown command: " + command);
                }

                String sender = in.readUTF();
                String fileName = in.readUTF();
                long size = in.readLong();

                if (fileName.isBlank() || fileName.contains("/")
                        || fileName.indexOf('\\') >= 0 || fileName.contains(":")
                        || fileName.equals(".") || fileName.equals("..")
                        || size < 0 || size > 25L * 1024 * 1024) {
                    throw new IOException("Invalid file information.");
                }

                byte[] data = new byte[(int) size];
                in.readFully(data);

                Path destination = folder.resolve(UUID.randomUUID() + "-" + fileName);
                Files.write(destination, data);

                System.out.println("Received " + fileName + " from " + sender);
                System.out.println("Saved to " + destination.toAbsolutePath());
            }
        } catch (IOException e) {
            if (!socket.isClosed()) {
                System.err.println("File receiver stopped: " + e.getMessage());
            }
        } finally {
            try {
                close();
            } catch (IOException e) {
                System.err.println("File connection close failed: " + e.getMessage());
            }
        }
    }

    public void close() throws IOException{
        if (socket != null) {
            socket.close();
        }
    }


}
