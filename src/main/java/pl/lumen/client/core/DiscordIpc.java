package pl.lumen.client.core;

import com.google.gson.JsonObject;
import java.io.*;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** Small client for Discord's local IPC protocol (Rich Presence). No external libraries. */
public final class DiscordIpc implements Closeable {
    private static final int HANDSHAKE = 0, FRAME = 1;

    private final InputStream in;
    private final OutputStream out;
    private final Closeable handle;

    private DiscordIpc(InputStream in, OutputStream out, Closeable handle) {
        this.in = in;
        this.out = out;
        this.handle = handle;
    }

    /** Connects to the running Discord client. Blocking: call off the game thread. */
    public static DiscordIpc connect(String applicationId) throws IOException {
        boolean windows = System.getProperty("os.name", "").toLowerCase().startsWith("windows");
        for (int i = 0; i < 10; i++) {
            if (windows) {
                String pipe = "\\\\.\\pipe\\discord-ipc-" + i;
                try {
                    RandomAccessFile file = new RandomAccessFile(pipe, "rw");
                    InputStream in = new InputStream() {
                        @Override public int read() throws IOException { return file.read(); }
                        @Override public int read(byte[] b, int off, int len) throws IOException { return file.read(b, off, len); }
                    };
                    OutputStream out = new OutputStream() {
                        @Override public void write(int b) throws IOException { file.write(b); }
                        @Override public void write(byte[] b, int off, int len) throws IOException { file.write(b, off, len); }
                    };
                    return handshake(new DiscordIpc(in, out, file), applicationId);
                } catch (FileNotFoundException ignored) {
                    // try the next pipe number
                }
            } else {
                for (String variable : new String[] {"XDG_RUNTIME_DIR", "TMPDIR", "TMP", "TEMP"}) {
                    String dir = System.getenv(variable);
                    if (dir != null && Files.exists(Path.of(dir, "discord-ipc-" + i))) {
                        return open(Path.of(dir, "discord-ipc-" + i), applicationId);
                    }
                }
                if (Files.exists(Path.of("/tmp", "discord-ipc-" + i))) return open(Path.of("/tmp", "discord-ipc-" + i), applicationId);
            }
        }
        throw new IOException("Discord is not running");
    }

    /** Connects to a specific unix socket. */
    public static DiscordIpc open(Path socket, String applicationId) throws IOException {
        SocketChannel channel = SocketChannel.open(StandardProtocolFamily.UNIX);
        try {
            channel.connect(UnixDomainSocketAddress.of(socket));
            return handshake(new DiscordIpc(Channels.newInputStream(channel), Channels.newOutputStream(channel), channel), applicationId);
        } catch (IOException e) {
            channel.close();
            throw e;
        }
    }

    private static DiscordIpc handshake(DiscordIpc ipc, String applicationId) throws IOException {
        JsonObject hello = new JsonObject();
        hello.addProperty("v", 1);
        hello.addProperty("client_id", applicationId);
        try {
            ipc.send(HANDSHAKE, hello);
            ipc.receive();
        } catch (IOException e) {
            ipc.close();
            throw e;
        }
        return ipc;
    }

    public void setActivity(String details, String state, long startEpochSeconds) throws IOException {
        JsonObject activity = new JsonObject();
        activity.addProperty("details", details);
        activity.addProperty("state", state);
        JsonObject timestamps = new JsonObject();
        timestamps.addProperty("start", startEpochSeconds);
        activity.add("timestamps", timestamps);
        JsonObject args = new JsonObject();
        args.addProperty("pid", ProcessHandle.current().pid());
        args.add("activity", activity);
        JsonObject command = new JsonObject();
        command.addProperty("cmd", "SET_ACTIVITY");
        command.add("args", args);
        command.addProperty("nonce", UUID.randomUUID().toString());
        send(FRAME, command);
        receive();
    }

    private void send(int opcode, JsonObject payload) throws IOException {
        byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
        ByteBuffer frame = ByteBuffer.allocate(8 + body.length).order(ByteOrder.LITTLE_ENDIAN);
        frame.putInt(opcode).putInt(body.length).put(body);
        out.write(frame.array());
        out.flush();
    }

    private String receive() throws IOException {
        ByteBuffer header = ByteBuffer.wrap(readExactly(8)).order(ByteOrder.LITTLE_ENDIAN);
        int opcode = header.getInt();
        int length = header.getInt();
        if (length < 0 || length > 65536) throw new IOException("Bad IPC frame");
        String body = new String(readExactly(length), StandardCharsets.UTF_8);
        if (opcode != FRAME) throw new IOException("Discord closed the connection: " + body);
        return body;
    }

    private byte[] readExactly(int n) throws IOException {
        byte[] data = in.readNBytes(n);
        if (data.length != n) throw new EOFException("Discord closed the connection");
        return data;
    }

    @Override public void close() {
        try {
            handle.close();
        } catch (IOException ignored) {
            // nothing useful to do when closing fails
        }
    }
}
