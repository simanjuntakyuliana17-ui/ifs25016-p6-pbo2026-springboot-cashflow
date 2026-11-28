package org.delcom.ifs25016springbootcashflow.framework.view;

import org.delcom.ifs25016springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25016springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25016springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25016springbootcashflow.domain.entity.Balance;
import org.delcom.ifs25016springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25016springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25016springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25016springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25016springbootcashflow.domain.entity.User;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25016springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25016springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25016springbootcashflow.usecase.FinanceAiUseCase;
import org.delcom.ifs25016springbootcashflow.usecase.FinanceUseCase;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Dashboard transaksi: kartu saldo, cari/filter/urut, tambah, hapus, bukti zoom, Generate AI. */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Cashflow")
public class FinanceView extends VerticalLayout {

    private static final String INCOME_COLOR = "#16A34A";
    private static final String EXPENSE_COLOR = "#DC2626";
    private static final String PRIMARY_COLOR = "#2563EB";

    private final FinanceUseCase finance;
    private final FinanceAiUseCase aiUseCase;
    private final IUserRepository users;
    private final FileStorage storage;
    private final FinancePresenter presenter;

    private final Span totalValue = new Span("0");
    private final Span incomeValue = new Span();
    private final Span expenseValue = new Span();
    private final Span balanceValue = new Span();

    private final TextField search = new TextField();
    private final ComboBox<TransactionTypeFilter> typeFilter = new ComboBox<>();
    private final ComboBox<SortOption> sort = new ComboBox<>();
    private final Grid<Transaction> grid = new Grid<>();

    private User currentUser;

    public FinanceView(FinanceUseCase finance, FinanceAiUseCase aiUseCase, IUserRepository users,
                       FileStorage storage, FinancePresenter presenter) {
        this.finance = finance;
        this.aiUseCase = aiUseCase;
        this.users = users;
        this.storage = storage;
        this.presenter = presenter;

        setSizeFull();
        getElement().setAttribute("role", "main");
        configureGrid();
        add(new H1("Catatan Keuangan"), buildSummary(), buildToolbar(), grid);
        setFlexGrow(1, grid);
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        currentUser = AuthSession.currentUser(users).orElse(null);
        refresh();
    }

    // ------------------------------------------------------------------ UI

    private Component buildSummary() {
        totalValue.getStyle().set("color", PRIMARY_COLOR);
        incomeValue.getStyle().set("color", INCOME_COLOR);
        expenseValue.getStyle().set("color", EXPENSE_COLOR);
        HorizontalLayout row = new HorizontalLayout(
                summaryCard("Total Transaksi", totalValue),
                summaryCard("Pemasukan", incomeValue),
                summaryCard("Pengeluaran", expenseValue),
                summaryCard("Saldo", balanceValue));
        row.setWidthFull();
        row.setPadding(false);
        row.getStyle().set("flex-wrap", "wrap");
        return row;
    }

    private Div summaryCard(String title, Span value) {
        Span label = new Span(title);
        label.addClassName("summary-title");
        value.addClassName("summary-value");
        Div card = new Div(label, value);
        card.addClassName("summary-card");
        return card;
    }

    private Component buildToolbar() {
        search.setLabel("Cari");
        search.setPlaceholder("Cari keterangan...");
        search.setPrefixComponent(VaadinIcon.SEARCH.create());
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.addValueChangeListener(e -> refresh());

        typeFilter.setLabel("Tipe");
        typeFilter.setItems(TransactionTypeFilter.values());
        typeFilter.setItemLabelGenerator(presenter::filterLabel);
        typeFilter.setValue(TransactionTypeFilter.ALL);
        typeFilter.setAllowCustomValue(false);
        typeFilter.addValueChangeListener(e -> refresh());

        sort.setLabel("Urutkan");
        sort.setItems(SortOption.values());
        sort.setItemLabelGenerator(SortOption::label);
        sort.setValue(SortOption.NEWEST_FIRST);
        sort.setAllowCustomValue(false);
        sort.addValueChangeListener(e -> refresh());

        Button reload = new Button("Muat ulang", VaadinIcon.REFRESH.create(), e -> refresh());
        Button ai = new Button("Generate AI", VaadinIcon.MAGIC.create(), e -> openAiDialog());
        Button income = new Button("Pemasukan", VaadinIcon.PLUS.create(), e -> openTransactionDialog(TransactionType.INCOME));
        income.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        Button expense = new Button("Pengeluaran", VaadinIcon.MINUS.create(), e -> openTransactionDialog(TransactionType.EXPENSE));
        expense.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);

        HorizontalLayout bar = new HorizontalLayout(search, typeFilter, sort, reload, ai, income, expense);
        bar.setWidthFull();
        bar.setPadding(false);
        bar.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.END);
        bar.getStyle().set("flex-wrap", "wrap");
        return bar;
    }

    private void configureGrid() {
        GridStyles.apply(grid);
        grid.setWidthFull();
        grid.addColumn(Transaction::id).setHeader("ID").setSortable(true).setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(Transaction::description).setHeader("Keterangan").setSortable(true).setFlexGrow(1);
        grid.addColumn(t -> presenter.formatMoney(t.amount())).setHeader("Jumlah")
                .setComparator(Comparator.comparingLong(Transaction::amount)).setAutoWidth(true);
        grid.addColumn(t -> presenter.typeLabel(t.type())).setHeader("Tipe").setSortable(true).setAutoWidth(true);
        grid.addComponentColumn(this::proofCell).setHeader("Bukti").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(t -> presenter.formatDate(t.createdAt())).setHeader("Waktu")
                .setComparator(Comparator.comparing(Transaction::createdAt)).setAutoWidth(true);
        grid.addComponentColumn(t -> {
            Button delete = new Button(VaadinIcon.TRASH.create(), e -> confirmDelete(t));
            delete.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR);
            delete.setTooltipText("Hapus");
            return delete;
        }).setHeader("Tindakan").setAutoWidth(true).setFlexGrow(0);
    }

    private Component proofCell(Transaction t) {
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
    }

    // ---------------------------------------------------------------- data

    private void refresh() {
        if (currentUser == null) {
            return;
        }
        try {
            grid.setItems(finance.listTransactions(currentUser.id(), search.getValue(),
                    typeFilter.getValue(), sort.getValue()));
            Balance balance = finance.getBalance(currentUser.id());
            totalValue.setText(String.valueOf(balance.count()));
            incomeValue.setText(presenter.formatMoney(balance.income()));
            expenseValue.setText(presenter.formatMoney(balance.expense()));
            balanceValue.setText(presenter.formatMoney(balance.balance()));
            balanceValue.getStyle().set("color", balance.balance() >= 0 ? INCOME_COLOR : EXPENSE_COLOR);
        } catch (DomainException e) {
            Toast.error(e.getMessage());
        }
    }

    // ------------------------------------------------------------- dialogs

    @SuppressWarnings("deprecation")
    private void openTransactionDialog(TransactionType type) {
        boolean income = type == TransactionType.INCOME;
        AppDialog dialog = new AppDialog(income ? "Tambah Pemasukan" : "Tambah Pengeluaran");
        dialog.setWidth("460px");

        TextField description = new TextField("Keterangan");
        description.setWidthFull();
        TextField amount = new TextField("Jumlah (Rp)");
        amount.setWidthFull();
        amount.setPlaceholder("contoh: 150000");

        byte[][] fileData = new byte[1][];
        String[] fileName = new String[1];
        Upload upload = new Upload(UploadHandler.inMemory((metadata, bytes) -> {
            fileData[0] = bytes;
            fileName[0] = metadata.fileName();
        }));
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/gif", "image/webp");
        upload.setMaxFiles(1);
        upload.setMaxFileSize(5 * 1024 * 1024);
        upload.setDropLabel(new Span("Bukti transaksi (opsional)"));
        upload.setWidthFull();

        ProgressBar progress = new ProgressBar();
        progress.setIndeterminate(true);
        progress.setVisible(false);

        VerticalLayout body = new VerticalLayout(description, amount, upload, progress);
        body.setPadding(false);
        dialog.add(body);

        Button cancel = new Button("Batal", e -> dialog.close());
        Button save = new Button("Simpan");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickListener(e -> {
            progress.setVisible(true);
            save.setEnabled(false);
            try {
                String proof = fileData[0] == null ? null : storage.store(fileName[0], fileData[0]);
                Transaction saved = finance.addTransaction(currentUser.id(), description.getValue(),
                        amount.getValue(), type, proof);
                Toast.success(presenter.messageAdded(saved));
                dialog.close();
                refresh();
            } catch (DomainException ex) {
                Toast.error(ex.getMessage());
            } finally {
                progress.setVisible(false);
                save.setEnabled(true);
            }
        });
        dialog.addFooterButtons(cancel, save);
        dialog.open();
    }

    private void confirmDelete(Transaction t) {
        AppDialog dialog = new AppDialog("Hapus Transaksi");
        dialog.add(new Span("Hapus transaksi " + presenter.formatTransaction(t) + " ?"));

        Button cancel = new Button("Batal", e -> dialog.close());
        Button delete = new Button("Hapus");
        delete.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        delete.addClickListener(e -> {
            try {
                finance.deleteTransaction(currentUser.id(), t.id());
                Toast.success(presenter.messageDeleted(t.id()));
                dialog.close();
                refresh();
            } catch (DomainException ex) {
                Toast.error(ex.getMessage());
            }
        });
        dialog.addFooterButtons(cancel, delete);
        dialog.open();
    }

    /** Prompt -> panggilan AI async (ProgressBar tampil) -> preview -> simpan. */
    private void openAiDialog() {
        AppDialog dialog = new AppDialog("Generate AI - Catatan Keuangan");
        dialog.setWidth("720px");

        TextArea prompt = new TextArea("Ceritakan transaksi Anda");
        prompt.setWidthFull();
        prompt.setMinHeight("110px");
        prompt.setPlaceholder("contoh: Gajian 5 juta, bayar kos 1,2 juta, beli kopi 25 ribu");

        Button process = new Button("Proses AI", VaadinIcon.MAGIC.create());
        process.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        ProgressBar progress = new ProgressBar();
        progress.setIndeterminate(true);
        progress.setVisible(false);

        Grid<AiGeneratedTransaction> preview = new Grid<>();
        GridStyles.apply(preview);
        preview.addColumn(AiGeneratedTransaction::description).setHeader("Keterangan").setFlexGrow(1);
        preview.addColumn(i -> presenter.formatMoney(i.amount())).setHeader("Jumlah").setAutoWidth(true);
        preview.addColumn(i -> presenter.typeLabel(i.type())).setHeader("Tipe").setAutoWidth(true);
        preview.setHeight("240px");

        Button cancel = new Button("Tutup", e -> dialog.close());
        Button add = new Button("Tambahkan ke Catatan");
        add.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SUCCESS);
        add.setEnabled(false);

        List<AiGeneratedTransaction>[] result = newResultHolder();

        process.addClickListener(e -> {
            UI ui = UI.getCurrent();
            String text = prompt.getValue();
            progress.setVisible(true);
            process.setEnabled(false);
            add.setEnabled(false);
            ui.setPollInterval(500);
            CompletableFuture
                    .supplyAsync(() -> {
                        try {
                            return aiUseCase.generateTransactions(text);
                        } catch (DomainException ex) {
                            throw new CompletionException(ex);
                        }
                    })
                    .whenComplete((items, error) -> ui.access(() -> {
                        progress.setVisible(false);
                        process.setEnabled(true);
                        ui.setPollInterval(-1);
                        if (error != null) {
                            Throwable cause = error.getCause() != null ? error.getCause() : error;
                            Toast.error(cause.getMessage());
                            return;
                        }
                        result[0] = items;
                        preview.setItems(items);
                        add.setEnabled(!items.isEmpty());
                    }));
        });

        add.addClickListener(e -> {
            try {
                int count = aiUseCase.saveGeneratedTransactions(currentUser.id(), result[0]);
                Toast.success(presenter.messageAiSaved(count));
                dialog.close();
                refresh();
            } catch (DomainException ex) {
                Toast.error(ex.getMessage());
            }
        });

        VerticalLayout body = new VerticalLayout(prompt, process, progress, preview);
        body.setPadding(false);
        dialog.add(body);
        dialog.addFooterButtons(cancel, add);
        dialog.open();
    }

    @SuppressWarnings("unchecked")
    private static List<AiGeneratedTransaction>[] newResultHolder() {
        return new List[1];
    }
}
