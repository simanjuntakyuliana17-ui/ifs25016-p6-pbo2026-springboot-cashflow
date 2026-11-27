package org.delcom.ifs25016springbootcashflow.framework.view;

import com.vaadin.flow.component.orderedlayout.VerticalLayout;

/** Kartu konten halaman (dipakai login, register, profil). */
public class PageCard extends VerticalLayout {

    public PageCard(String maxWidth) {
        setPadding(true);
        setSpacing(true);
        setWidthFull();
        setMaxWidth(maxWidth);
        getStyle()
                .set("background", "var(--lumo-base-color)")
                .set("border-radius", "12px")
                .set("box-shadow", "0 4px 16px rgba(0,0,0,0.10)")
                .set("box-sizing", "border-box");
    }
}
