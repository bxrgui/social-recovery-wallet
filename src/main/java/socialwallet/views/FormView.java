package socialwallet.views;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

/** Shared layout of the create, load and recover pages: a title, an explanation and one form. */
abstract class FormView extends VerticalLayout {

    protected final void build(String title, String explanation, Button submit, Component... fields) {
        addClassName("wallet-view");
        setAlignItems(Alignment.CENTER);

        H1 heading = new H1(title);
        heading.addClassName("wallet-title");

        Paragraph info = new Paragraph(explanation);
        info.addClassName("wallet-info");

        Div card = new Div(info);
        card.addClassName("wallet-card");
        for (Component field : fields) {
            if (field instanceof HasSize sized) {
                sized.setWidthFull();
            }
            card.add(field);
        }
        submit.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
        submit.setWidthFull();
        card.add(submit);

        Button back = new Button("Back to wallet", e -> openWallet());
        back.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        add(heading, card, back);
    }

    protected final void openWallet() {
        getUI().ifPresent(ui -> ui.navigate(WalletView.class));
    }

    static void showSuccess(String message) {
        Notification.show(message, 3000, Notification.Position.BOTTOM_CENTER)
                .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    static void showError(String message) {
        Notification.show(message, 6000, Notification.Position.BOTTOM_CENTER)
                .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
