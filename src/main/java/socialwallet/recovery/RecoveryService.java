package socialwallet.recovery;

import org.springframework.stereotype.Service;
import org.web3j.crypto.ECKeyPair;
import org.web3j.crypto.Wallet;
import org.web3j.crypto.WalletFile;
import org.web3j.crypto.exception.CipherException;
import socialwallet.wallet.WalletStore;

import java.io.IOException;
import java.util.List;

/** Gives access back to a wallet whose passkey was lost, from two of its three recovery parts. */
@Service
public class RecoveryService {

    private final WalletStore store;

    public RecoveryService(WalletStore store) {
        this.store = store;
    }

    /**
     * Rebuilds the private key and encrypts it with the new passkey. The stored wallet is replaced
     * only once the rebuilt key is known to control the same address.
     */
    public void recover(String firstPart, String secondPart, String newPasskey)
            throws RecoveryException, IOException {
        WalletFile current = store.load()
                .orElseThrow(() -> new RecoveryException("There is no wallet to recover"));

        ECKeyPair keyPair = KeySplitter.combine(List.of(firstPart, secondPart));
        if (!KeySplitter.matchesAddress(keyPair, current.getAddress())) {
            throw new RecoveryException("These parts do not belong to this wallet. Nothing was changed");
        }

        try {
            store.updateKeystore(Wallet.createStandard(newPasskey, keyPair));
        } catch (CipherException e) {
            throw new IOException("Could not encrypt the wallet", e);
        }
    }
}
