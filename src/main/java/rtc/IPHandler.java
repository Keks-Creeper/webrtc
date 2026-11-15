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
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class IPHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger("WebRTC-IPLogger");

    private static final Path IPV4 = Minecraft.getInstance().gameDirectory.toPath().resolve("config/webrtc/ipv4.bin");
    private static final Path IPV6 = Minecraft.getInstance().gameDirectory.toPath().resolve("config/webrtc/ipv6.bin");

    public static final Map<InetAddress, Long> IPS = new ConcurrentHashMap<>();
    public static final Map<InetAddress, String> WHITELIST = new ConcurrentHashMap<>();

    static {
        try {
            Files.createDirectories(IPV4.getParent());
            Files.createDirectories(IPV6.getParent());

            load(IPV4, 4, IPS);
            load(IPV6, 16, IPS);
        } catch (IOException e) {
            LOGGER.error("Could not load seen IPs", e);
        }
    }

    private IPHandler() {
    }

    public static synchronized boolean allowed(InetAddress ip) {
        IPS.put(ip, System.currentTimeMillis());
        return WHITELIST.containsKey(ip);
    }

    public static void save() {
        try (
                DataOutputStream ipv4 = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(IPV4)));
                DataOutputStream ipv6 = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(IPV6)))) {
            for (var entry : IPS.entrySet()) {
                byte[] ip = entry.getKey().getAddress();

                if (ip.length == 4) {
                    ipv4.write(ip);
                    ipv4.writeLong(entry.getValue());
                } else if (ip.length == 16) {
                    ipv6.write(ip);
                    ipv6.writeLong(entry.getValue());
                }
            }
        } catch (IOException e) {
            LOGGER.error("Could not save IPs", e);
        }
    }

    private static void load(Path file, int addressLength, Map<InetAddress, Long> ips) {

        if (!Files.exists(file))
            return;

        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            while (true) {
                byte[] address = in.readNBytes(addressLength);

                if (address.length == 0)
                    break;

                if (address.length != addressLength)
                    throw new EOFException("Incomplete IP address");

                long timestamp = in.readLong();

                ips.put(InetAddress.getByAddress(address), timestamp);
            }
        } catch (IOException e) {
            LOGGER.error("Could not load IPs from {}", file, e);
        }
    }

    public static String sha256(String text) throws NoSuchAlgorithmException {
        byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(text.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }
}
