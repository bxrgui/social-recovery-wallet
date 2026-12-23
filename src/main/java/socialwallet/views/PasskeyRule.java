package socialwallet.views;

import com.vaadin.flow.component.textfield.PasswordField;

/** The rule every new passkey follows, with its error messages. */
final class PasskeyRule {

    static final int MIN_LENGTH = 8;

    private PasskeyRule() {
    }

    static boolean check(PasswordField passkey, PasswordField confirmation) {
        passkey.setInvalid(false);
        confirmation.setInvalid(false);

        if (passkey.getValue().length() < MIN_LENGTH) {
            passkey.setInvalid(true);
            passkey.setErrorMessage("At least " + MIN_LENGTH + " characters");
            return false;
        }
        if (!passkey.getValue().equals(confirmation.getValue())) {
            confirmation.setInvalid(true);
            confirmation.setErrorMessage("The passkeys do not match");
            return false;
        }
        return true;
    }
}
