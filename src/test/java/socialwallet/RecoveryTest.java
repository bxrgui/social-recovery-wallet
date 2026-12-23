package socialwallet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.web3j.crypto.Wallet;
import org.web3j.crypto.exception.CipherException;
import socialwallet.recovery.RecoveryException;
import socialwallet.recovery.RecoveryParts;
import socialwallet.recovery.RecoveryService;
import socialwallet.wallet.WalletService;
import socialwallet.wallet.WalletStore;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs against real files and real encryption. No network is needed. */
class RecoveryTest {

    private static final String OLD = "old passkey";
    private static final String NEW = "new passkey";
    private static final String UNUSED_RPC = "http://localhost:1";
    private static final long SEPOLIA = 11155111;

    @TempDir
    Path directory;

    private WalletStore store;
    private WalletService wallets;
    private RecoveryService recovery;

    @BeforeEach
    void setUp() throws Exception {
        store = new WalletStore(directory.toString());
        wallets = new WalletService(store, UNUSED_RPC, SEPOLIA);
        recovery = new RecoveryService(store);
    }

    @Test
    void ownerAndFriendRecoverTheSameWalletWithANewPasskey() throws Exception {
        RecoveryParts parts = wallets.createWallet(OLD);
        String address = wallets.getAddress().orElseThrow();

        recovery.recover(parts.owner(), parts.friend(), NEW);

        assertEquals(address, wallets.getAddress().orElseThrow());
        assertNotNull(Wallet.decrypt(NEW, store.load().orElseThrow()));
        assertThrows(CipherException.class, () -> Wallet.decrypt(OLD, store.load().orElseThrow()));
    }

    /** The hackathon version deleted the wallet here, and reported a success. */
    @Test
    void partsOfAnotherWalletLeaveTheWalletUntouched(@TempDir Path other) throws Exception {
        wallets.createWallet(OLD);
        byte[] before = Files.readAllBytes(directory.resolve("wallet.json"));
        RecoveryParts foreign =
                new WalletService(new WalletStore(other.toString()), UNUSED_RPC, SEPOLIA).createWallet(OLD);

        assertThrows(RecoveryException.class,
                () -> recovery.recover(foreign.owner(), foreign.friend(), NEW));

        assertArrayEquals(before, Files.readAllBytes(directory.resolve("wallet.json")));
    }

    @Test
    void mixedPartsAreRefused(@TempDir Path other) throws Exception {
        RecoveryParts mine = wallets.createWallet(OLD);
        RecoveryParts foreign =
                new WalletService(new WalletStore(other.toString()), UNUSED_RPC, SEPOLIA).createWallet(OLD);
        assertThrows(RecoveryException.class,
                () -> recovery.recover(mine.owner(), foreign.friend(), NEW));
        assertNotNull(Wallet.decrypt(OLD, store.load().orElseThrow()));
    }

    @Test
    void recoveryNeedsAWallet() {
        assertThrows(RecoveryException.class, () -> recovery.recover("1:AA", "2:AA", NEW));
    }

    @Test
    void importKeepsTheAddressAndArchivesThePreviousWallet() throws Exception {
        wallets.createWallet(OLD);
        String json = Files.readString(directory.resolve("wallet.json"));
        String first = wallets.getAddress().orElseThrow();
        wallets.createWallet(OLD);

        RecoveryParts parts = wallets.importWallet(json, OLD);

        assertEquals(first, wallets.getAddress().orElseThrow());
        recovery.recover(parts.friend(), parts.owner(), NEW);
        try (Stream<Path> archived = Files.list(directory.resolve("archive"))) {
            assertEquals(2, archived.count());
        }
    }

    @Test
    void importWithAWrongPasskeyChangesNothing() throws Exception {
        wallets.createWallet(OLD);
        String json = Files.readString(directory.resolve("wallet.json"));
        assertThrows(IllegalArgumentException.class, () -> wallets.importWallet(json, "wrong"));
        assertThrows(IllegalArgumentException.class, () -> wallets.importWallet("{}", OLD));
        assertEquals(json, Files.readString(directory.resolve("wallet.json")));
    }

    @Test
    void theOwnersAndFriendsPartsAreNeverStored() throws Exception {
        RecoveryParts parts = wallets.createWallet(OLD);
        try (Stream<Path> files = Files.walk(directory).filter(Files::isRegularFile)) {
            for (Path file : files.toList()) {
                String content = Files.readString(file);
                assertTrue(!content.contains(parts.owner()) && !content.contains(parts.friend()));
            }
        }
    }

    @Test
    void mainnetIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new WalletService(store, UNUSED_RPC, 1));
    }
}
