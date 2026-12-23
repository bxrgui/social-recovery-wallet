package socialwallet.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import socialwallet.recovery.RecoveryParts;
import socialwallet.wallet.WalletService;

@Route("create-wallet")
@PageTitle("Create wallet")
public class CreateWalletView extends FormView {

    private final WalletService walletService;
    private final PasswordField passkey = new PasswordField("Passkey");
    private final PasswordField confirmation = new PasswordField("Confirm passkey");

    public CreateWalletView(WalletService walletService) {
        this.walletService = walletService;
        passkey.setHelperText("At least " + PasskeyRule.MIN_LENGTH + " characters");
        build("Create wallet",
                "The passkey encrypts your private key. You will also get two recovery parts: "
                        + "one for you and one for a friend you trust.",
                new Button("Create wallet", e -> submit()),
                passkey, confirmation);
    }

    private void submit() {
        if (PasskeyRule.check(passkey, confirmation)) {
            ReplaceDialog.runOrConfirm(walletService, this::create);
        }
    }

    private void create() {
        try {
            RecoveryParts parts = walletService.createWallet(passkey.getValue());
            passkey.clear();
            confirmation.clear();
            new RecoveryPartsDialog(parts, this::openWallet).open();
        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }
}
