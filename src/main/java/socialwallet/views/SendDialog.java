package socialwallet.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import socialwallet.wallet.WalletService;

import java.math.BigDecimal;

class SendDialog extends Dialog {

    private final WalletService walletService;
    private final Runnable afterSend;
    private final TextField recipient = new TextField("Recipient address");
    private final BigDecimalField amount = new BigDecimalField("Amount (ETH)");
    private final PasswordField passkey = new PasswordField("Passkey");

    SendDialog(WalletService walletService, Runnable afterSend) {
        this.walletService = walletService;
        this.afterSend = afterSend;

        setHeaderTitle("Send ETH");
        recipient.setPlaceholder("0x...");
        recipient.setWidthFull();
        recipient.setErrorMessage("Enter a valid Ethereum address");
        amount.setWidthFull();
        amount.setErrorMessage("The amount must be greater than 0");
        passkey.setWidthFull();
        passkey.setErrorMessage("Enter your passkey");

        VerticalLayout form = new VerticalLayout(recipient, amount, passkey);
        form.setPadding(false);
        form.setWidth("22rem");
        form.setMaxWidth("100%");
        add(form);

        Button confirm = new Button("Send", e -> send());
        confirm.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        getFooter().add(new Button("Cancel", e -> close()), confirm);
    }

    private void send() {
        String to = recipient.getValue().trim();
        BigDecimal value = amount.getValue();
        recipient.setInvalid(!to.matches("^0x[0-9a-fA-F]{40}$"));
        amount.setInvalid(value == null || value.signum() <= 0);
        passkey.setInvalid(passkey.isEmpty());
        if (recipient.isInvalid() || amount.isInvalid() || passkey.isInvalid()) {
            return;
        }
        try {
            String hash = walletService.sendEth(to, value, passkey.getValue());
            close();
            FormView.showSuccess("Sent. Transaction: " + hash);
            afterSend.run();
        } catch (RuntimeException e) {
            FormView.showError("Transaction failed: " + e.getMessage());
        }
    }
}
