package io.socket.parser;

import org.json.JSONArray;
import org.json.JSONException;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class MalformedPacketTest {
    private static final String BINARY_HEADER =
            "51-[\"audio\",{\"_placeholder\":true,\"num\":0}]";

    @Test
    public void malformedHeadersAreDecodingExceptionsAndAllowNextPacket() {
        String[] invalid = {null, "", "7", "\u0662[\"event\"]", "5", "5-", "51", "5x-[\"event\"]",
                "5-1-[\"event\"]", "52147483648-[\"event\"]", "2", "3", "51-", "2/room",
                "22147483648[\"event\"]", "2[]", "2[null]", "2[\"event\"]garbage"};
        IOParser.Decoder decoder = new IOParser.Decoder();
        List<Packet> packets = new ArrayList<Packet>();
        decoder.onDecoded(packets::add);
        for (int i = 0; i < invalid.length; i++) {
            rejectString(decoder, invalid[i]);
            assertNull(decoder.reconstructor);
            decoder.add("2[\"ok\",{}]");
            assertEquals(i + 1, packets.size());
        }
    }

    @Test
    public void invalidAttachmentIndicesAndCountsAreRejectedBeforeBuffering() {
        String[] invalid = {
                "51-[\"event\"]",
                "51-[\"event\",{\"_placeholder\":true,\"num\":1}]",
                "51-[\"event\",{\"_placeholder\":true,\"num\":-1}]",
                "51-[\"event\",{\"_placeholder\":true,\"num\":0.5}]",
                "51-[\"event\",{\"_placeholder\":true,\"num\":\"0\"}]",
                "51-[\"event\",{\"_placeholder\":true}]",
                "50-[\"event\",{\"_placeholder\":true,\"num\":0}]",
                "52147483647-[\"event\"]"
        };
        IOParser.Decoder decoder = new IOParser.Decoder();
        for (String frame : invalid) {
            rejectString(decoder, frame);
            assertNull(decoder.reconstructor);
        }
    }

    @Test
    public void unsolicitedAndNullBinaryFramesAreDecodingExceptions() {
        IOParser.Decoder decoder = new IOParser.Decoder();
        rejectBinary(decoder, new byte[0]);
        rejectBinary(decoder, null);
        decoder.add(BINARY_HEADER);
        rejectBinary(decoder, null);
        assertNull(decoder.reconstructor);
    }

    @Test
    public void interruptedBinaryPacketClearsStateForNextPacket() {
        IOParser.Decoder decoder = new IOParser.Decoder();
        List<Packet> packets = new ArrayList<Packet>();
        decoder.onDecoded(packets::add);
        decoder.add(BINARY_HEADER);
        rejectString(decoder, "2[\"interrupted\"]");
        rejectBinary(decoder, new byte[] {1});
        decoder.add("2[\"recovered\"]");
        assertEquals(1, packets.size());
    }

    @Test
    public void zeroAttachmentPacketDoesNotLeaveReconstructionState() {
        IOParser.Decoder decoder = new IOParser.Decoder();
        List<Packet> packets = new ArrayList<Packet>();
        decoder.onDecoded(packets::add);
        decoder.add("50-[\"empty\"]");
        assertNull(decoder.reconstructor);
        rejectBinary(decoder, new byte[0]);
        decoder.add("2[\"next\"]");
        assertEquals(2, packets.size());
    }

    @Test
    public void validNamespaceBinaryPacketAndEmptyAttachmentStillDecode() throws JSONException {
        IOParser.Decoder decoder = new IOParser.Decoder();
        List<Packet> packets = new ArrayList<Packet>();
        decoder.onDecoded(packets::add);
        decoder.add("51-/chat,17[\"audio\",{\"_placeholder\":true,\"num\":0}]");
        assertTrue(packets.isEmpty());
        decoder.add(new byte[0]);
        assertEquals(1, packets.size());
        assertEquals("/chat", packets.get(0).nsp);
        assertEquals(17, packets.get(0).id);
        assertArrayEquals(new byte[0], (byte[]) ((JSONArray) packets.get(0).data).get(1));
        assertNull(decoder.reconstructor);
        rejectBinary(decoder, new byte[] {1});
    }

    @Test
    public void legacyConnectAndDisconnectWithoutPayloadRemainValid() {
        IOParser.Decoder decoder = new IOParser.Decoder();
        List<Packet> packets = new ArrayList<Packet>();
        decoder.onDecoded(packets::add);
        decoder.add("0");
        decoder.add("0/chat");
        decoder.add("1/chat");
        decoder.add("2[\"event\",{}] \n\t");
        assertEquals(4, packets.size());
    }

    @Test
    public void destroyDropsIncompletePacketAndDecoderCanBeReused() {
        IOParser.Decoder decoder = new IOParser.Decoder();
        decoder.add(BINARY_HEADER);
        decoder.destroy();
        assertNull(decoder.reconstructor);
        rejectBinary(decoder, new byte[] {1});
        List<Packet> packets = new ArrayList<Packet>();
        decoder.onDecoded(packets::add);
        decoder.add(BINARY_HEADER);
        decoder.add(new byte[] {2});
        assertEquals(1, packets.size());
    }

    private static void rejectString(IOParser.Decoder decoder, String frame) {
        try {
            decoder.add(frame);
            fail("Expected DecodingException for " + frame);
        } catch (DecodingException expected) {
            // Other runtime exceptions must fail the test.
        }
    }

    private static void rejectBinary(IOParser.Decoder decoder, byte[] frame) {
        try {
            decoder.add(frame);
            fail("Expected DecodingException for binary frame");
        } catch (DecodingException expected) {
            // Other runtime exceptions must fail the test.
        }
    }
}
