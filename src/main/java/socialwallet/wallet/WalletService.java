package socialwallet.wallet;

import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.web3j.crypto.Credentials;
import org.web3j.crypto.ECKeyPair;
import org.web3j.crypto.Keys;
import org.web3j.crypto.Wallet;
import org.web3j.crypto.WalletFile;
import org.web3j.crypto.WalletUtils;
import org.web3j.crypto.exception.CipherException;
import org.web3j.protocol.ObjectMapperFactory;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.DefaultBlockParameterName;
import org.web3j.protocol.core.methods.request.Transaction;
import org.web3j.protocol.core.methods.response.EthEstimateGas;
import org.web3j.protocol.core.methods.response.EthSendTransaction;
import org.web3j.protocol.http.HttpService;
import org.web3j.tx.RawTransactionManager;
import org.web3j.utils.Convert;
import socialwallet.recovery.KeySplitter;
import socialwallet.recovery.RecoveryParts;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.security.GeneralSecurityException;
import java.util.Optional;

@Service
public class WalletService {

    private static final BigInteger MIN_GAS = BigInteger.valueOf(100_000);
    private static final long ETHEREUM_MAINNET = 1;

    private final WalletStore store;
    private final Web3j web3;
    private final long chainId;

    public WalletService(
            WalletStore store,
            @Value("${wallet.rpc-url:https://ethereum-sepolia-rpc.publicnode.com}") String rpcUrl,
            @Value("${wallet.chain-id:11155111}") long chainId) {
        if (chainId == ETHEREUM_MAINNET) {
            throw new IllegalArgumentException("This prototype only runs on test networks");
        }
        this.store = store;
        this.web3 = Web3j.build(new HttpService(rpcUrl));
        this.chainId = chainId;
    }

    @PreDestroy
    void shutdown() {
        web3.shutdown();
    }

    /** The address is stored in plain text, so no passkey is needed. */
    public Optional<String> getAddress() {
        return loadWallet().map(wallet -> "0x" + wallet.getAddress());
    }

    public BigDecimal getBalance() {
        String address = "0x" + requireWallet().getAddress();
        try {
            BigInteger wei = web3.ethGetBalance(address, DefaultBlockParameterName.LATEST)
                    .send().getBalance();
            return Convert.fromWei(new BigDecimal(wei), Convert.Unit.ETHER);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not reach the network", e);
        }
    }

    /** Creates a wallet and returns its recovery parts, which are never shown again. */
    public RecoveryParts createWallet(String passkey) {
        try {
            return encryptAndStore(Keys.createEcKeyPair(), passkey);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not create the wallet", e);
        }
    }

    /** Loads a wallet from its encrypted JSON and returns new recovery parts for it. */
    public RecoveryParts importWallet(String keystoreJson, String passkey) {
        WalletFile wallet;
        try {
            wallet = ObjectMapperFactory.getObjectMapper().readValue(keystoreJson, WalletFile.class);
        } catch (IOException e) {
            throw new IllegalArgumentException("This is not a valid wallet file");
        }
        if (wallet == null || wallet.getCrypto() == null) {
            throw new IllegalArgumentException("This is not a valid wallet file");
        }
        return encryptAndStore(decrypt(wallet, passkey), passkey);
    }

    public String sendEth(String toAddress, BigDecimal amount, String passkey) {
        if (!WalletUtils.isValidAddress(toAddress)) {
            throw new IllegalArgumentException("Invalid recipient address");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }

        Credentials credentials = Credentials.create(decrypt(requireWallet(), passkey));

        try {
            BigInteger value = Convert.toWei(amount, Convert.Unit.ETHER).toBigIntegerExact();
            BigInteger gasPrice = web3.ethGasPrice().send().getGasPrice();

            EthEstimateGas estimate = web3.ethEstimateGas(
                    Transaction.createEtherTransaction(
                            credentials.getAddress(), null, null, null, toAddress, value)).send();
            if (estimate.hasError()) {
                throw new IllegalStateException(
                        "Recipient rejects this transfer: " + estimate.getError().getMessage());
            }

            BigInteger gasLimit = estimate.getAmountUsed()
                    .multiply(BigInteger.valueOf(13)).divide(BigInteger.TEN)   // +30% headroom
                    .max(MIN_GAS);                                             // never below the floor

            RawTransactionManager txManager =
                    new RawTransactionManager(web3, credentials, chainId);

            EthSendTransaction tx = txManager.sendTransaction(
                    gasPrice, gasLimit, toAddress, "", value);

            if (tx.hasError()) {
                throw new IllegalStateException(tx.getError().getMessage());
            }

            String hash = tx.getTransactionHash();
            if (hash == null || !hash.matches("^0x[0-9a-fA-F]{64}$")) {
                throw new IllegalStateException("Node returned no valid transaction hash: " + hash);
            }
            return hash;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not reach the network", e);
        }
    }

    private RecoveryParts encryptAndStore(ECKeyPair keyPair, String passkey) {
        try {
            RecoveryParts parts = KeySplitter.split(keyPair);
            store.save(Wallet.createStandard(passkey, keyPair), parts.server());
            return parts;
        } catch (CipherException e) {
            throw new IllegalStateException("Could not encrypt the wallet", e);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store the wallet", e);
        }
    }

    private Optional<WalletFile> loadWallet() {
        try {
            return store.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the wallet", e);
        }
    }

    private WalletFile requireWallet() {
        return loadWallet().orElseThrow(() -> new IllegalStateException("No wallet found"));
    }

    private static ECKeyPair decrypt(WalletFile wallet, String passkey) {
        try {
            return Wallet.decrypt(passkey, wallet);
        } catch (CipherException e) {
            throw new IllegalArgumentException("Wrong passkey");
        }
    }
}
