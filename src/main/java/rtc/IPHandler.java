package rtc;

import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class IPHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger("WebRTC-IPLogger");

    public static final Map<InetAddress, Long> IPS = new ConcurrentHashMap<>();
    public static final Map<InetAddress, RTCUser> WHITELIST = new ConcurrentHashMap<>();

    public record RTCUser(InetAddress ip, Long t, String name, String pw, boolean forgot) {
    }

    public static synchronized boolean allowed(InetAddress ip) {
        IPS.put(ip, System.currentTimeMillis());
        return WHITELIST.containsKey(ip);
    }

    // IDGAF ABT READABILITY
    public static String sha256(String text) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            LOGGER.error("Sha256 failed {}", e);
            return "";
        }
    }

}
