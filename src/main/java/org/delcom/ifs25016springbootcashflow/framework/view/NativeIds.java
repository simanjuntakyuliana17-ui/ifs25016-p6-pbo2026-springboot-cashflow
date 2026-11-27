package org.delcom.ifs25016springbootcashflow.framework.view;

import com.vaadin.flow.component.Component;

/**
 * setId() Vaadin hanya menaruh ID di wrapper web component. Untuk Selenium/Cypress,
 * ID harus berada di elemen input native (slot="input").
 */
public final class NativeIds {

    private static final String JS = """
            const el = this;
            const apply = () => { if (el.inputElement) { el.inputElement.id = $0; return true; } return false; };
            if (!apply()) { setTimeout(apply, 0); setTimeout(apply, 200); }
            """;

    private NativeIds() {
    }

    public static void setInputId(Component field, String id) {
        field.addAttachListener(e -> field.getElement().executeJs(JS, id));
    }
}
