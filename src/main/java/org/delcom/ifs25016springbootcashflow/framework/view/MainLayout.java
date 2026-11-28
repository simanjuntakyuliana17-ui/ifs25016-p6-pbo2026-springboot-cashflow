package org.delcom.ifs25016springbootcashflow.framework.view;

import org.delcom.ifs25016springbootcashflow.domain.entity.User;
import org.delcom.ifs25016springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25016springbootcashflow.framework.auth.AuthSession;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Nav;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.menubar.MenuBarVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import java.util.Optional;

/** Layout terproteksi: sidebar + menu avatar. Mengalihkan ke /login bila sesi kosong. */
public class MainLayout extends AppLayout implements BeforeEnterObserver {

    private final IUserRepository users;
    private boolean built;

    public MainLayout(IUserRepository users) {
        this.users = users;
        setPrimarySection(Section.DRAWER);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> user = AuthSession.currentUser(users);
        if (user.isEmpty()) {
            event.forwardTo(LoginView.class);
            return;
        }
        if (!built) {
            build(user.get());
        }
    }

    private void build(User user) {
        built = true;

        Span title = new Span("Cashflow");
        title.addClassName("app-title");

        Avatar avatar = new Avatar(user.fullName());
        if (user.photoPath() != null) {
            avatar.setImage("/uploads/" + user.photoPath());
        }
        MenuBar userMenu = new MenuBar();
        userMenu.addThemeVariants(MenuBarVariant.LUMO_TERTIARY_INLINE);
        var item = userMenu.addItem(avatar);
        item.getSubMenu().addItem("Profil", e -> UI.getCurrent().navigate(ProfileView.class));
        item.getSubMenu().addItem("Keluar", e -> logout());

        HorizontalLayout header = new HorizontalLayout(new DrawerToggle(), title, userMenu);
        header.setWidthFull();
        header.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        header.expand(title);
        header.getStyle().set("padding-right", "var(--lumo-space-m)");
        Header banner = new Header(header);
        banner.getStyle().set("width", "100%");
        addToNavbar(banner);

        SideNav nav = new SideNav();
        nav.addItem(new SideNavItem("Cashflow", FinanceView.class, VaadinIcon.WALLET.create()));
        nav.addItem(new SideNavItem("Profil", ProfileView.class, VaadinIcon.USER.create()));
        if (user.isAdmin()) {
            nav.addItem(new SideNavItem("Pengguna", UsersView.class, VaadinIcon.USERS.create()));
            nav.addItem(new SideNavItem("Transaksi User", UserTransactionsView.class, VaadinIcon.EYE.create()));
        }
        Nav navigation = new Nav(nav);
        navigation.getElement().setAttribute("aria-label", "Menu utama");
        addToDrawer(navigation);
    }

    private void logout() {
        AuthSession.logout();
        UI.getCurrent().navigate(LoginView.class);
        UI.getCurrent().getPage().reload();
    }
}
