package org.delcom.ifs25016springbootcashflow.framework.view;

import org.delcom.ifs25016springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25016springbootcashflow.domain.entity.Balance;
import org.delcom.ifs25016springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25016springbootcashflow.domain.entity.User;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25016springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25016springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25016springbootcashflow.usecase.FinanceUseCase;
import org.delcom.ifs25016springbootcashflow.usecase.UserUseCase;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.OptionalParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import java.util.Comparator;
import java.util.Optional;

/** Khusus ADMIN: transaksi user lain, read-only. */
@Route(value = "user-transactions", layout = MainLayout.class)
@PageTitle("Transaksi User | Cashflow")
public class UserTransactionsView extends VerticalLayout implements HasUrlParameter<Integer>, BeforeEnterObserver {

    private final UserUseCase userUseCase;
    private final FinanceUseCase finance;
    private final IUserRepository users;
    private final FinancePresenter presenter;

    private final ComboBox<User> picker = new ComboBox<>("Pilih pengguna");
    private final Span summary = new Span();
    private final Grid<Transaction> grid = new Grid<>();
    private Integer preselectedId;

    public UserTransactionsView(UserUseCase userUseCase, FinanceUseCase finance,
                                IUserRepository users, FinancePresenter presenter) {
        this.userUseCase = userUseCase;
        this.finance = finance;
        this.users = users;
        this.presenter = presenter;

        setSizeFull();
        getElement().setAttribute("role", "main");
        picker.setItemLabelGenerator(u -> u.fullName() + " (" + u.username() + ")");
        picker.setWidth("360px");
        picker.addValueChangeListener(e -> load(e.getValue()));
        summary.getStyle().set("font-weight", "600");

        GridStyles.apply(grid);
        grid.addColumn(Transaction::id).setHeader("ID").setSortable(true).setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(Transaction::description).setHeader("Keterangan").setSortable(true).setFlexGrow(1);
        grid.addColumn(t -> presenter.formatMoney(t.amount())).setHeader("Jumlah")
                .setComparator(Comparator.comparingLong(Transaction::amount)).setAutoWidth(true);
        grid.addColumn(t -> presenter.typeLabel(t.type())).setHeader("Tipe").setSortable(true).setAutoWidth(true);
        grid.addComponentColumn(t -> {
            if (t.proofPath() == null) {
                return new Span("-");
            }
            String src = "/uploads/" + t.proofPath();
            Image thumb = new Image(src, "Bukti transaksi");
            thumb.setWidth("44px");
            thumb.setHeight("44px");
            thumb.getStyle().set("object-fit", "cover").set("border-radius", "6px").set("cursor", "pointer");
            thumb.addClickListener(e -> new ImagePreviewDialog(src, "Bukti Transaksi [" + t.id() + "]").open());
            return thumb;
        }).setHeader("Bukti").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(t -> presenter.formatDate(t.createdAt())).setHeader("Waktu")
                .setComparator(Comparator.comparing(Transaction::createdAt)).setAutoWidth(true);

        add(new H1("Transaksi Pengguna (read-only)"), picker, summary, grid);
        setFlexGrow(1, grid);
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter Integer parameter) {
        this.preselectedId = parameter;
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
            var all = userUseCase.listUsers();
            picker.setItems(all);
            if (preselectedId != null) {
                all.stream().filter(u -> u.id().equals(preselectedId)).findFirst().ifPresent(picker::setValue);
            }
        } catch (DomainException e) {
            Toast.error(e.getMessage());
        }
    }

    private void load(User user) {
        if (user == null) {
            grid.setItems();
            summary.setText("");
            return;
        }
        try {
            grid.setItems(finance.listTransactions(user.id(), null, null, null));
            Balance b = finance.getBalance(user.id());
            summary.setText(b.count() + " transaksi | Pemasukan " + presenter.formatMoney(b.income())
                    + " | Pengeluaran " + presenter.formatMoney(b.expense()) + " | "
                    + presenter.formatBalance(b));
        } catch (DomainException e) {
            Toast.error(e.getMessage());
        }
    }
}
