package socialwallet.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.textfield.TextField;
import socialwallet.recovery.RecoveryParts;

/**
 * Shows the owner's and the friend's recovery parts, once. The button stays disabled for ten
 * seconds, counted in the browser, so that nobody closes the dialog by reflex.
 */
class RecoveryPartsDialog extends Dialog {

    private static final int SECONDS = 10;

    private final Button close = new Button("I saved both parts", e -> close());

    RecoveryPartsDialog(RecoveryParts parts, Runnable afterClose) {
        setHeaderTitle("Save your recovery parts");
        setCloseOnEsc(false);
        setCloseOnOutsideClick(false);
        setWidth("28rem");
        setMaxWidth("100%");

        add(new Paragraph("These two parts recover your wallet if you forget the passkey. "
                        + "They won't be shown again."),
                part("Your part: write it down", parts.owner()),
                part("Your friend's part: give it to them in person", parts.friend()),
                new Paragraph("Don't keep both in the same place: together, they open the wallet."));

        close.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        getFooter().add(close);
        addOpenedChangeListener(e -> {
            if (!e.isOpened()) {
                afterClose.run();
            }
        });
    }

    private static TextField part(String label, String value) {
        TextField field = new TextField(label);
        field.setValue(value);
        field.setReadOnly(true);
        field.setWidthFull();
        return field;
    }

    @Override
    public void open() {
        super.open();
        close.getElement().executeJs("""
                const button = this;
                const label = button.textContent;
                let remaining = $0;
                button.disabled = true;
                button.textContent = label + ' (' + remaining + ')';
                const timer = setInterval(() => {
                    remaining--;
                    button.textContent = remaining > 0 ? label + ' (' + remaining + ')' : label;
                    if (remaining <= 0) {
                        clearInterval(timer);
                        button.disabled = false;
                    }
                }, 1000);
                """, SECONDS);
    }
}
