package org.delcom.ifs25016springbootcashflow.framework.view;

import org.delcom.ifs25016springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25016springbootcashflow.domain.entity.User;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25016springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25016springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25016springbootcashflow.usecase.UserUseCase;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;

@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Profil | Cashflow")
public class ProfileView extends VerticalLayout {

    private final UserUseCase userUseCase;
    private final IUserRepository users;
    private final FileStorage storage;

    private final Avatar avatar = new Avatar();
    private final TextField fullName = new TextField("Nama lengkap");
    private final PasswordField newPassword = new PasswordField("Password baru (kosongkan bila tidak diubah)");
    private final ProgressBar progress = new ProgressBar();
    private final Button save = new Button("Simpan");

    private final byte[][] photoData = new byte[1][];
    private final String[] photoName = new String[1];
    private User currentUser;

    @SuppressWarnings("deprecation")
    public ProfileView(UserUseCase userUseCase, IUserRepository users, FileStorage storage) {
        this.userUseCase = userUseCase;
        this.users = users;
        this.storage = storage;

        setSizeFull();
        getElement().setAttribute("role", "main");
        setAlignItems(FlexComponent.Alignment.CENTER);

        avatar.setHeight("96px");
        avatar.setWidth("96px");
        fullName.setWidthFull();
        newPassword.setWidthFull();

        Upload upload = new Upload(UploadHandler.inMemory((metadata, bytes) -> {
            photoData[0] = bytes;
            photoName[0] = metadata.fileName();
        }));
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/gif", "image/webp");
        upload.setMaxFiles(1);
        upload.setMaxFileSize(5 * 1024 * 1024);
        upload.setDropLabel(new Span("Foto profil (opsional)"));
        upload.setWidthFull();

        progress.setIndeterminate(true);
        progress.setVisible(false);

        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickListener(e -> doSave());

        PageCard card = new PageCard("520px");
        card.setAlignItems(FlexComponent.Alignment.CENTER);
        card.add(new H1("Profil"), avatar, fullName, newPassword, upload, progress, save);
        add(card);
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        currentUser = AuthSession.currentUser(users).orElse(null);
        if (currentUser == null) {
            return;
        }
        fullName.setValue(currentUser.fullName());
        avatar.setName(currentUser.fullName());
        if (currentUser.photoPath() != null) {
            avatar.setImage("/uploads/" + currentUser.photoPath());
        }
    }

    private void doSave() {
        progress.setVisible(true);
        save.setEnabled(false);
        try {
            if (photoData[0] != null) {
                String path = storage.store(photoName[0], photoData[0]);
                userUseCase.updatePhoto(currentUser.id(), path);
            }
            userUseCase.updateProfile(currentUser.id(), fullName.getValue(), newPassword.getValue());
            Toast.success("Profil berhasil disimpan");
            UI.getCurrent().getPage().reload();
        } catch (DomainException ex) {
            Toast.error(ex.getMessage());
        } finally {
            progress.setVisible(false);
            save.setEnabled(true);
        }
    }
}
