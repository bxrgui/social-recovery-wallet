package socialwallet.recovery;

/** Recovery was refused. The message can be shown to the user, and the stored wallet is unchanged. */
public class RecoveryException extends Exception {

    private static final long serialVersionUID = 1L;

    public RecoveryException(String message) {
        super(message);
    }
}
