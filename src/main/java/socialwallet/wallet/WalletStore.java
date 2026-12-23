package socialwallet.wallet;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.web3j.crypto.WalletFile;
import org.web3j.protocol.ObjectMapperFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

/**
 * Plays the role of the wallet provider's server. It holds the encrypted wallet and one of the
 * three recovery parts, never the passkey or the private key.
 */
@Service
public class WalletStore {

    private final Path walletFile;
    private final Path partFile;
    private final Path archive;

    public WalletStore(@Value("${wallet.dir:data}") String directory) throws IOException {
        Path root = Path.of(directory);
        this.walletFile = root.resolve("wallet.json");
        this.partFile = root.resolve("server-part.txt");
        this.archive = root.resolve("archive");
        Files.createDirectories(archive);
    }

    public synchronized Optional<WalletFile> load() throws IOException {
        if (!Files.exists(walletFile)) {
            return Optional.empty();
        }
        return Optional.of(ObjectMapperFactory.getObjectMapper()
                .readValue(Files.readString(walletFile), WalletFile.class));
    }

    /** Stores a wallet with its server part. A wallet already there is archived, not deleted. */
    public synchronized void save(WalletFile wallet, String serverPart) throws IOException {
        archiveCurrent();
        writeAtomically(partFile, serverPart);
        writeAtomically(walletFile, toJson(wallet));
    }

    /** Replaces the encrypted wallet after a passkey change. The recovery parts stay valid. */
    public synchronized void updateKeystore(WalletFile wallet) throws IOException {
        writeAtomically(walletFile, toJson(wallet));
    }

    private void archiveCurrent() throws IOException {
        Optional<WalletFile> current = load();
        if (current.isEmpty()) {
            return;
        }
        Path folder = Files.createTempDirectory(archive, current.get().getAddress() + "-");
        Files.copy(walletFile, folder.resolve(walletFile.getFileName()));
        if (Files.exists(partFile)) {
            Files.copy(partFile, folder.resolve(partFile.getFileName()));
        }
    }

    /** Writes next to the target, then renames: a crash never leaves half a file behind. */
    private static void writeAtomically(Path target, String content) throws IOException {
        Path temporary = Files.createTempFile(target.toAbsolutePath().getParent(), "write-", ".tmp");
        try {
            Files.writeString(temporary, content);
            Files.move(temporary, target,
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static String toJson(WalletFile wallet) throws IOException {
        return ObjectMapperFactory.getObjectMapper().writeValueAsString(wallet);
    }
}
