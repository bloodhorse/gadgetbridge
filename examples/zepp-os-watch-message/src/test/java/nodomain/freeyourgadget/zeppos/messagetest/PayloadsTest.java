package nodomain.freeyourgadget.zeppos.messagetest;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class PayloadsTest {
    @Test
    public void roundTripKeepsBinaryBytes() {
        final byte[] body = new byte[] {0x00, (byte) 0xff, 0x20};
        assertArrayEquals(body, Payloads.decode(Payloads.encode(body)));
    }

    @Test
    public void appIdIsDecimalAndNotAPackageName() {
        assertEquals("391257", Payloads.canonicalAppId("0391257"));
        assertNull(Payloads.canonicalAppId("org.example.watchapp"));
        assertNull(Payloads.canonicalAppId("4294967296"));
    }

    @Test
    public void rejectsInvalidBase64AndOversizedBodies() {
        assertNull(Payloads.decode("%%%"));
        assertNull(Payloads.decode("YQ"));
        assertNull(Payloads.encode(new byte[Payloads.MAX_BODY_LENGTH + 1]));
        assertEquals(Payloads.MAX_BODY_LENGTH, Payloads.encode(new byte[Payloads.MAX_BODY_LENGTH]).length() > 0
                ? Payloads.MAX_BODY_LENGTH : -1);
    }
}
