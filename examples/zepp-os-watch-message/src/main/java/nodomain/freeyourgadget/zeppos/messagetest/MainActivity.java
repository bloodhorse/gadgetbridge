package nodomain.freeyourgadget.zeppos.messagetest;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import java.util.Locale;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity implements MessageReceiver.Listener {
    private static final int DISPLAY_CHARS = 4000;

    private EditText gadgetbridgePackage;
    private EditText deviceAddress;
    private EditText appId;
    private EditText payload;
    private TextView status;
    private TextView received;

    @Override
    protected void onCreate(final Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        gadgetbridgePackage = findViewById(R.id.gadgetbridge_package);
        deviceAddress = findViewById(R.id.device_address);
        appId = findViewById(R.id.app_id);
        payload = findViewById(R.id.payload);
        status = findViewById(R.id.status);
        received = findViewById(R.id.received);
        final Button listen = findViewById(R.id.listen);
        final Button send = findViewById(R.id.send);
        listen.setOnClickListener(v -> listen());
        send.setOnClickListener(v -> sendPayload());
    }

    @Override
    protected void onStart() {
        super.onStart();
        MessageReceiver.addListener(this);
        render();
    }

    @Override
    protected void onStop() {
        MessageReceiver.removeListener(this);
        super.onStop();
    }

    @Override
    public void onMessagesChanged() {
        render();
    }

    private void listen() {
        final Intent intent = command();
        if (intent == null) {
            return;
        }
        sendBroadcast(intent);
        status.setText(R.string.status_listening);
    }

    private void sendPayload() {
        final byte[] body = Payloads.utf8(payload.getText().toString());
        if (body == null) {
            status.setText(R.string.status_too_large);
            return;
        }
        final String encoded = Payloads.encode(body);
        if (encoded == null) {
            status.setText(R.string.status_too_large);
            return;
        }
        final Intent intent = command();
        if (intent == null) {
            return;
        }
        intent.putExtra(Payloads.EXTRA_PAYLOAD, encoded);
        sendBroadcast(intent);
        status.setText(getString(R.string.status_sent, body.length));
    }

    private Intent command() {
        final String target = gadgetbridgePackage.getText().toString().trim();
        if (target.isEmpty() || !target.contains(".")) {
            status.setText(R.string.status_need_package);
            return null;
        }
        final String address = deviceAddress.getText().toString().trim().toUpperCase(Locale.ROOT);
        if (!address.matches("^([0-9A-F]{2}:){5}[0-9A-F]{2}$")) {
            status.setText(R.string.status_need_address);
            return null;
        }
        final String canonical = Payloads.canonicalAppId(appId.getText().toString().trim());
        if (canonical == null) {
            status.setText(R.string.status_need_app_id);
            return null;
        }
        final Intent reply = new Intent(this, MessageReceiver.class);
        final PendingIntent replyTo = PendingIntent.getBroadcast(this, 0, reply, PendingIntent.FLAG_IMMUTABLE);
        return new Intent(Payloads.COMMAND_SEND)
                .setPackage(target)
                .putExtra(Payloads.EXTRA_DEVICE, address)
                .putExtra(Payloads.EXTRA_APP_ID, canonical)
                .putExtra(Payloads.EXTRA_REPLY_TO, replyTo);
    }

    private void render() {
        final StringBuilder builder = new StringBuilder();
        for (final MessageReceiver.Incoming message : MessageReceiver.recent()) {
            if (builder.length() > 0) {
                builder.append("\n\n");
            }
            builder.append(getString(R.string.received_line, message.device, message.appId, message.body.length));
            builder.append('\n');
            builder.append(show(message.body));
        }
        received.setText(builder.toString());
    }

    private String show(final byte[] body) {
        final CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            final String text = decoder.decode(ByteBuffer.wrap(body)).toString();
            if (text.length() <= DISPLAY_CHARS) {
                return text;
            }
            return text.substring(0, DISPLAY_CHARS) + getString(R.string.received_truncated, body.length);
        } catch (final CharacterCodingException e) {
            return hex(body);
        }
    }

    private String hex(final byte[] body) {
        final int shown = Math.min(body.length, 128);
        final StringBuilder builder = new StringBuilder(shown * 2);
        for (int i = 0; i < shown; i++) {
            builder.append(Character.forDigit((body[i] >> 4) & 0xf, 16));
            builder.append(Character.forDigit(body[i] & 0xf, 16));
        }
        if (shown < body.length) {
            builder.append(getString(R.string.received_truncated, body.length));
        }
        return builder.toString();
    }
}
