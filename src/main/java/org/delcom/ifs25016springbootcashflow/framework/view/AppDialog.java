package org.delcom.ifs25016springbootcashflow.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.dialog.Dialog;

/**
 * Dialog standar aplikasi: header biru primer (#2563EB, teks putih), footer abu-abu (#F3F4F6)
 * dengan border-top, dan semua tombol aksi rata kanan (flex-end).
 */
public class AppDialog extends Dialog {

    public AppDialog(String title) {
        setHeaderTitle(title);
        setCloseOnOutsideClick(false);
        addClassName("app-dialog");
        getHeader().getElement().getStyle()
                .set("background-color", "#2563EB")
                .set("color", "#FFFFFF");
        getFooter().getElement().getStyle()
                .set("background-color", "#F3F4F6")
                .set("border-top", "1px solid #D1D5DB")
                .set("display", "flex")
                .set("justify-content", "flex-end")
                .set("gap", "var(--lumo-space-s)");
    }

    public void addFooterButtons(Component... buttons) {
        getFooter().add(buttons);
    }
}
