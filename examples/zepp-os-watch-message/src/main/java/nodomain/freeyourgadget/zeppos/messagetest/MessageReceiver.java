package nodomain.freeyourgadget.zeppos.messagetest;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class MessageReceiver extends BroadcastReceiver {
    public static final class Incoming {
        public final String device;
        public final String appId;
        public final byte[] body;

        Incoming(final String device, final String appId, final byte[] body) {
            this.device = device;
            this.appId = appId;
            this.body = body;
        }
    }

    public interface Listener {
        void onMessagesChanged();
    }

    private static final int MAX_RECENT = 20;
    private static final ArrayDeque<Incoming> RECENT = new ArrayDeque<>();
    private static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    public static void addListener(final Listener listener) {
        LISTENERS.add(listener);
    }

    public static void removeListener(final Listener listener) {
        LISTENERS.remove(listener);
    }

    public static List<Incoming> recent() {
        synchronized (RECENT) {
            return new ArrayList<>(RECENT);
        }
    }

    @Override
    public void onReceive(final Context context, final Intent intent) {
        if (context == null || intent == null || !Payloads.ACTION_RECEIVE.equals(intent.getAction())) {
            return;
        }
        if (!context.getPackageName().equals(intent.getPackage())) {
            return;
        }
        final byte[] body = Payloads.decode(intent.getStringExtra(Payloads.EXTRA_PAYLOAD));
        if (body == null) {
            return;
        }
        final String device = intent.getStringExtra(Payloads.EXTRA_DEVICE);
        final String appId = intent.getStringExtra(Payloads.EXTRA_APP_ID);
        synchronized (RECENT) {
            RECENT.addFirst(new Incoming(device == null ? "" : device, appId == null ? "" : appId, body));
            while (RECENT.size() > MAX_RECENT) {
                RECENT.removeLast();
            }
        }
        for (final Listener listener : LISTENERS) {
            listener.onMessagesChanged();
        }
    }
}
