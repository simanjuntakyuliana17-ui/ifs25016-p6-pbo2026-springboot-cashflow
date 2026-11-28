package org.delcom.ifs25016springbootcashflow.framework.view;

import org.delcom.ifs25016springbootcashflow.domain.entity.User;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25016springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25016springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25016springbootcashflow.usecase.UserUseCase;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import java.util.Optional;

/** Khusus ADMIN: daftar semua pengguna. */
@Route(value = "users", layout = MainLayout.class)
@PageTitle("Pengguna | Cashflow")
public class UsersView extends VerticalLayout implements BeforeEnterObserver {

    private final UserUseCase userUseCase;
    private final IUserRepository users;
    private final Grid<User> grid = new Grid<>();

    public UsersView(UserUseCase userUseCase, IUserRepository users) {
        this.userUseCase = userUseCase;
        this.users = users;

        setSizeFull();
        getElement().setAttribute("role", "main");
        GridStyles.apply(grid);
        grid.addColumn(User::id).setHeader("ID").setSortable(true).setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(User::username).setHeader("Username").setSortable(true);
        grid.addColumn(User::fullName).setHeader("Nama").setSortable(true).setFlexGrow(1);
        grid.addColumn(u -> u.role().name()).setHeader("Role").setSortable(true).setAutoWidth(true);
        grid.addComponentColumn(u -> {
            Button open = new Button("Lihat Transaksi",
                    e -> UI.getCurrent().navigate(UserTransactionsView.class, u.id()));
            open.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            return open;
        }).setHeader("Tindakan").setAutoWidth(true).setFlexGrow(0);

        add(new H1("Daftar Pengguna"), grid);
        setFlexGrow(1, grid);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> user = AuthSession.currentUser(users);
        if (user.isEmpty() || !user.get().isAdmin()) {
            event.forwardTo(FinanceView.class);
        }
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        try {
            grid.setItems(userUseCase.listUsers());
        } catch (DomainException e) {
            Toast.error(e.getMessage());
        }
    }
}
