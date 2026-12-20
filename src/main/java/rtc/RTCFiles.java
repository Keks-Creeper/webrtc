package rtc;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import net.minecraft.client.Minecraft;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RTCFiles {

    private static final Logger LOGGER = LoggerFactory.getLogger("WebRTC-IPLogger");

    private static final Path IP_FILE = Minecraft.getInstance().gameDirectory.toPath().resolve("config/webrtc/ip.bin");
    private static final Path WHITELIST_FILE = Minecraft.getInstance().gameDirectory.toPath().resolve("config/webrtc/whitelist.bin");

    public static void init() {
        try {
            Files.createDirectories(IP_FILE.getParent());
            load(IP_FILE, IPHandler.IPS);

            //Files.createDirectories(WHITELIST_FILE.getParent());
            //load(WHITELIST_FILE, IPHandler.WHITELIST);
        } catch (IOException e) {
            LOGGER.error("Could not initialize IP storage", e);
        }
    }

    public static void save() {
        try (DataOutputStream file = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(IP_FILE)))) {

            var ipv4 = IPHandler.IPS.entrySet().stream()
                    .filter(e -> e.getKey().getAddress().length == 4)
                    .toList();

            var ipv6 = IPHandler.IPS.entrySet().stream()
                    .filter(e -> e.getKey().getAddress().length == 16)
                    .toList();

            file.writeInt(ipv4.size());
            for (var entry : ipv4) {
                file.write(entry.getKey().getAddress());
                file.writeLong(entry.getValue());
            }
            for (var entry : ipv6) {
                file.write(entry.getKey().getAddress());
                file.writeLong(entry.getValue());
            }

        } catch (IOException e) {
            LOGGER.error("Could not save IPs", e);
        }
    }

    private static void load(Path file, Map<InetAddress, Long> ips) {

        if (!Files.exists(file))
            return;

        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            int addressLength = 4;
            int ipv4s = in.readInt();
            int i = 0;
            while (true) {
                if (i++ >= ipv4s)
                    addressLength = 16;

                byte[] address = in.readNBytes(addressLength);

                if (address.length == 0)
                    break;

                long timestamp = in.readLong();

                ips.put(InetAddress.getByAddress(address), timestamp);
            }
        } catch (Exception e) {
            LOGGER.error("Could not load IPs from {}", file, e);
        }
    }

    // IDGAF ABT READABILITY
    private static void writeString(DataOutputStream out, String value, int length) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > length)
            throw new IOException("String exceeds maximum length of " + length + " bytes");
        out.write(bytes);
        out.write(new byte[length - bytes.length]);
    }

    private static String readString(DataInputStream in, int length) throws IOException {
        byte[] bytes = in.readNBytes(length);
        if (bytes.length != length)
            throw new EOFException("Incomplete string");
        int end = bytes.length;
        while (end > 0 && bytes[end - 1] == 0)
            end--;
        return new String(bytes, 0, end, StandardCharsets.UTF_8);
    }
}
