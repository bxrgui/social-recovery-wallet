package socialwallet;

import org.junit.jupiter.api.Test;
import org.web3j.crypto.ECKeyPair;
import org.web3j.crypto.Keys;
import socialwallet.recovery.KeySplitter;
import socialwallet.recovery.RecoveryException;
import socialwallet.recovery.RecoveryParts;

import java.math.BigInteger;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeySplitterTest {

    @Test
    void anyTwoPartsRebuildTheKeyInAnyOrder() throws Exception {
        ECKeyPair key = Keys.createEcKeyPair();
        RecoveryParts parts = KeySplitter.split(key);

        for (List<String> pair : List.of(
                List.of(parts.owner(), parts.friend()),
                List.of(parts.friend(), parts.owner()),
                List.of(parts.owner(), parts.server()),
                List.of(parts.friend(), parts.server()))) {
            assertEquals(key.getPrivateKey(), KeySplitter.combine(pair).getPrivateKey());
        }
    }

    @Test
    void keysStartingWithZerosKeepTheirLength() throws Exception {
        ECKeyPair key = ECKeyPair.create(BigInteger.TWO);
        RecoveryParts parts = KeySplitter.split(key);
        assertEquals(BigInteger.TWO,
                KeySplitter.combine(List.of(parts.owner(), parts.friend())).getPrivateKey());
    }

    @Test
    void theSamePartTwiceIsRefused() throws Exception {
        String part = KeySplitter.split(Keys.createEcKeyPair()).owner();
        assertThrows(RecoveryException.class, () -> KeySplitter.combine(List.of(part, part)));
    }

    @Test
    void malformedPartsAreRefused() throws Exception {
        String good = KeySplitter.split(Keys.createEcKeyPair()).owner();
        for (String bad : List.of("", "2", "2:", "2:not base64!", "x:AAAA", "2:AAAA",
                "9" + good.substring(1), "0" + good.substring(1), "2" + good.substring(1, 20))) {
            assertThrows(RecoveryException.class, () -> KeySplitter.combine(List.of(good, bad)), bad);
        }
    }

    @Test
    void addressCheckAcceptsBothSpellings() throws Exception {
        ECKeyPair key = Keys.createEcKeyPair();
        String address = Keys.getAddress(key);
        assertTrue(KeySplitter.matchesAddress(key, address));
        assertTrue(KeySplitter.matchesAddress(key, Keys.toChecksumAddress(address)));
        assertFalse(KeySplitter.matchesAddress(Keys.createEcKeyPair(), address));
    }

    @Test
    void partsAreNotPrinted() throws Exception {
        RecoveryParts parts = KeySplitter.split(Keys.createEcKeyPair());
        assertFalse(parts.toString().contains(parts.owner()));
    }
}
