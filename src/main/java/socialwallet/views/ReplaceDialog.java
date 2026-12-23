package socialwallet.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Paragraph;
import socialwallet.wallet.WalletService;

/** Asks before a wallet takes the place of the current one. */
final class ReplaceDialog {

    private ReplaceDialog() {
    }

    static void runOrConfirm(WalletService walletService, Runnable action) {
        if (walletService.getAddress().isEmpty()) {
            action.run();
            return;
        }
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Replace the current wallet?");
        dialog.setWidth("26rem");
        dialog.setMaxWidth("100%");
        dialog.add(new Paragraph("The app holds one wallet at a time. The current one, still encrypted, "
                + "moves to the archive folder on the server."));

        Button replace = new Button("Replace", e -> {
            dialog.close();
            action.run();
        });
        replace.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(new Button("Cancel", e -> dialog.close()), replace);
        dialog.open();
    }
}
