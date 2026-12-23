package socialwallet.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import socialwallet.recovery.RecoveryException;
import socialwallet.recovery.RecoveryService;

import java.io.IOException;

@Route("recovery")
@PageTitle("Recover wallet")
public class RecoveryView extends FormView {

    private final RecoveryService recoveryService;
    private final TextField first = new TextField("Your recovery part");
    private final TextField second = new TextField("Your friend's recovery part");
    private final PasswordField passkey = new PasswordField("New passkey");
    private final PasswordField confirmation = new PasswordField("Confirm new passkey");

    public RecoveryView(RecoveryService recoveryService) {
        this.recoveryService = recoveryService;
        passkey.setHelperText("At least " + PasskeyRule.MIN_LENGTH + " characters");
        build("Recover wallet",
                "Enter your part and your friend's part, then choose a new passkey.",
                new Button("Recover wallet", e -> submit()),
                first, second, passkey, confirmation);
    }

    private void submit() {
        if (!PasskeyRule.check(passkey, confirmation)) {
            return;
        }
        try {
            recoveryService.recover(first.getValue(), second.getValue(), passkey.getValue());
            showSuccess("Wallet recovered. Use your new passkey from now on");
            openWallet();
        } catch (RecoveryException e) {
            showError(e.getMessage());
        } catch (IOException e) {
            showError("The wallet could not be saved. Nothing was changed");
        }
    }
}
