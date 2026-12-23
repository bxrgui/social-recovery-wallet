package socialwallet.views;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import socialwallet.wallet.WalletService;

import java.util.Optional;

@Route("")
@PageTitle("Wallet")
public class WalletView extends VerticalLayout {

    private final WalletService walletService;
    private final Span address = new Span();
    private final Span balance = new Span();
    private final Button send = new Button("Send ETH", VaadinIcon.PAPERPLANE.create(), e -> openSendDialog());

    public WalletView(WalletService walletService) {
        this.walletService = walletService;
        addClassName("wallet-view");
        setAlignItems(Alignment.CENTER);

        H1 title = new H1("My wallet");
        title.addClassName("wallet-title");
        Span network = new Span("Test network: this ETH has no value");
        network.addClassName("wallet-testnet");

        balance.addClassName("wallet-balance");
        address.addClassName("wallet-address");
        Div balanceRow = new Div(balance, new Span("ETH"));
        balanceRow.addClassName("wallet-balance-row");
        Div card = new Div(new Span("Balance"), balanceRow, address);
        card.addClassName("wallet-card");

        send.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
        Button refresh = new Button(VaadinIcon.REFRESH.create(), e -> refresh());
        refresh.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_LARGE);
        refresh.setAriaLabel("Refresh balance");
        Div actions = new Div(send, refresh);
        actions.addClassName("wallet-actions");

        add(title, network, card, actions,
                link("Create a wallet", CreateWalletView.class),
                link("Load an existing wallet", LoadWalletView.class),
                link("Forgot your passkey?", RecoveryView.class));
        refresh();
    }

    private Button link(String label, Class<? extends Component> view) {
        Button button = new Button(label, e -> getUI().ifPresent(ui -> ui.navigate(view)));
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        return button;
    }

    private void refresh() {
        Optional<String> current = walletService.getAddress();
        address.setText(current.orElse("No wallet yet"));
        send.setEnabled(current.isPresent());
        if (current.isEmpty()) {
            balance.setText("0");
            return;
        }
        try {
            balance.setText(walletService.getBalance().stripTrailingZeros().toPlainString());
        } catch (RuntimeException e) {
            balance.setText("?");
            FormView.showError("The balance is unavailable: the network did not answer");
        }
    }

    private void openSendDialog() {
        new SendDialog(walletService, this::refresh).open();
    }
}
