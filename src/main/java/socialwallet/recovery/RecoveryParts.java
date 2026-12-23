package socialwallet.recovery;

/**
 * The three parts of a private key. Any two of them rebuild the key, one alone reveals nothing.
 *
 * @param owner  kept by the owner of the wallet
 * @param friend handed by the owner to a trusted friend
 * @param server kept by the server
 */
public record RecoveryParts(String owner, String friend, String server) {

    /** Hides the parts, so that they can't end up in a log by mistake. */
    @Override
    public String toString() {
        return "RecoveryParts[hidden]";
    }
}
