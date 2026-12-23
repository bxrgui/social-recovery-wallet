package socialwallet.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import socialwallet.recovery.RecoveryParts;
import socialwallet.wallet.WalletService;

@Route("load-wallet")
@PageTitle("Load wallet")
public class LoadWalletView extends FormView {

    private final WalletService walletService;
    private final TextArea keystore = new TextArea("Encrypted wallet");
    private final PasswordField passkey = new PasswordField("Passkey");

    public LoadWalletView(WalletService walletService) {
        this.walletService = walletService;
        keystore.setPlaceholder("{\"address\": \"...\", \"crypto\": { ... }}");
        keystore.setMinHeight("9rem");
        keystore.setMaxHeight("16rem");
        build("Load wallet",
                "Paste the encrypted JSON of your wallet and enter its passkey. "
                        + "You will get new recovery parts.",
                new Button("Load wallet", e -> submit()),
                keystore, passkey);
    }

    private void submit() {
        keystore.setInvalid(keystore.isEmpty());
        keystore.setErrorMessage("Paste the wallet JSON");
        passkey.setInvalid(passkey.isEmpty());
        passkey.setErrorMessage("Enter the passkey");
        if (!keystore.isEmpty() && !passkey.isEmpty()) {
            ReplaceDialog.runOrConfirm(walletService, this::load);
        }
    }

    private void load() {
        try {
            RecoveryParts parts = walletService.importWallet(keystore.getValue().trim(), passkey.getValue());
            keystore.clear();
            passkey.clear();
            new RecoveryPartsDialog(parts, this::openWallet).open();
        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }
}
