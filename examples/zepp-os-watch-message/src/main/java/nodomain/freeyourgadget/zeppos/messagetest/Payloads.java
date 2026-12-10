package nodomain.freeyourgadget.zeppos.messagetest;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class Payloads {
    public static final int MAX_BODY_LENGTH = (1024 * 1024 / 2 / 4) * 3;
    public static final String COMMAND_SEND = "nodomain.freeyourgadget.gadgetbridge.command.SEND_WATCH_APP_MESSAGE";
    public static final String ACTION_RECEIVE = "nodomain.freeyourgadget.gadgetbridge.action.WATCH_APP_MESSAGE";
    public static final String EXTRA_DEVICE = "device";
    public static final String EXTRA_APP_ID = "appId";
    public static final String EXTRA_PAYLOAD = "payload";
    public static final String EXTRA_REPLY_TO = "replyTo";

    private Payloads() {
    }

    public static String canonicalAppId(final String raw) {
        if (raw == null || raw.isEmpty() || raw.length() > 10) {
            return null;
        }
        for (int i = 0; i < raw.length(); i++) {
            final char c = raw.charAt(i);
            if (c < '0' || c > '9') {
                return null;
            }
        }
        final long value;
        try {
            value = Long.parseLong(raw);
        } catch (final NumberFormatException e) {
            return null;
        }
        if (value > 0xffffffffL) {
            return null;
        }
        return Long.toString(value);
    }

    public static String encode(final byte[] body) {
        if (body == null || body.length > MAX_BODY_LENGTH) {
            return null;
        }
        return Base64.getEncoder().encodeToString(body);
    }

    public static byte[] decode(final String base64) {
        if (!isCanonicalBase64(base64)) {
            return null;
        }
        try {
            final byte[] body = Base64.getDecoder().decode(base64);
            if (body.length > MAX_BODY_LENGTH) {
                return null;
            }
            return body;
        } catch (final IllegalArgumentException e) {
            return null;
        }
    }

    private static boolean isCanonicalBase64(final String value) {
        if (value == null || (value.length() & 3) != 0) {
            return false;
        }
        int padding = 0;
        for (int i = 0; i < value.length(); i++) {
            final char c = value.charAt(i);
            if (c == '=') {
                padding++;
                if (padding > 2) {
                    return false;
                }
            } else if (padding > 0 || !isBase64Char(c)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isBase64Char(final char c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '+' || c == '/';
    }

    public static byte[] utf8(final String text) {
        if (text == null) {
            return null;
        }
        final byte[] body = text.getBytes(StandardCharsets.UTF_8);
        if (body.length > MAX_BODY_LENGTH) {
            return null;
        }
        return body;
    }
}
