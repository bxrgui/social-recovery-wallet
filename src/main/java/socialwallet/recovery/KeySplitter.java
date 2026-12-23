package socialwallet.recovery;

import com.codahale.shamir.Scheme;
import org.web3j.crypto.ECKeyPair;
import org.web3j.crypto.Keys;
import org.web3j.crypto.Sign;
import org.web3j.utils.Numeric;

import java.math.BigInteger;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Splits a private key with Shamir's Secret Sharing (2 parts out of 3) and rebuilds it.
 * A part is written as {@code number:base64}, for example {@code 1:4kZ...=}.
 */
public final class KeySplitter {

    public static final int TOTAL = 3;
    public static final int THRESHOLD = 2;
    private static final int KEY_BYTES = 32;

    private KeySplitter() {
    }

    public static RecoveryParts split(ECKeyPair keyPair) {
        byte[] secret = Numeric.toBytesPadded(keyPair.getPrivateKey(), KEY_BYTES);
        try {
            Map<Integer, byte[]> parts = scheme().split(secret);
            return new RecoveryParts(encode(1, parts), encode(2, parts), encode(3, parts));
        } finally {
            Arrays.fill(secret, (byte) 0);
        }
    }

    /**
     * Rebuilds a key from its parts. Shamir's scheme can't tell whether the parts belong together:
     * wrong parts give a wrong key, not an error. Always compare the address of the result with
     * the address of the wallet, as {@link RecoveryService} does.
     */
    public static ECKeyPair combine(List<String> encodedParts) throws RecoveryException {
        Map<Integer, byte[]> parts = new HashMap<>();
        for (String encoded : encodedParts) {
            decodeInto(parts, encoded);
        }
        if (parts.size() < THRESHOLD) {
            throw new RecoveryException("Enter " + THRESHOLD + " different recovery parts");
        }

        byte[] secret = scheme().join(parts);
        try {
            BigInteger privateKey = new BigInteger(1, secret);
            if (privateKey.signum() == 0 || privateKey.compareTo(Sign.CURVE_PARAMS.getN()) >= 0) {
                throw new RecoveryException("These parts do not belong together");
            }
            return ECKeyPair.create(privateKey);
        } finally {
            Arrays.fill(secret, (byte) 0);
        }
    }

    /** Whether the key controls this address, written with or without the 0x prefix. */
    public static boolean matchesAddress(ECKeyPair keyPair, String address) {
        return Keys.getAddress(keyPair).equalsIgnoreCase(Numeric.cleanHexPrefix(address));
    }

    private static Scheme scheme() {
        return new Scheme(new SecureRandom(), TOTAL, THRESHOLD);
    }

    private static String encode(int number, Map<Integer, byte[]> parts) {
        return number + ":" + Base64.getEncoder().encodeToString(parts.get(number));
    }

    private static void decodeInto(Map<Integer, byte[]> parts, String encoded) throws RecoveryException {
        String[] pieces = encoded == null ? new String[0] : encoded.trim().split(":", 2);
        try {
            int number = Integer.parseInt(pieces[0].trim());
            byte[] value = Base64.getDecoder().decode(pieces[1].trim());
            if (number < 1 || number > TOTAL || value.length != KEY_BYTES) {
                throw new IllegalArgumentException("number or length out of range");
            }
            parts.put(number, value);
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
            throw new RecoveryException("A recovery part looks incomplete. It starts with 1:, 2: or 3:");
        }
    }
}
