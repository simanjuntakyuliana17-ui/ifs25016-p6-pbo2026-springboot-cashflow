package org.delcom.ifs25016springbootcashflow.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

/** Konfigurasi global loading indicator Vaadin (bar glowing di atas layar, delay responsif). */
@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {

    /** Elemen bawaan Vaadin ini ada di luar landmark; role=status membuatnya dianggap live region. */
    private static final String A11Y_JS = """
            const mark = () => document.querySelectorAll('vaadin-connection-indicator')
                .forEach(e => { if (e.getAttribute('role') !== 'status') e.setAttribute('role', 'status'); });
            mark();
            new MutationObserver(mark).observe(document.body, { childList: true });
            """;

    @Override
    public void serviceInit(ServiceInitEvent event) {
        // <title> bawaan agar tidak pernah kosong sebelum router Vaadin memasang judul halaman
        event.addIndexHtmlRequestListener(response -> response.getDocument().title("Cashflow"));
        event.getSource().addUIInitListener(uiEvent -> {
            UI ui = uiEvent.getUI();
            ui.getLoadingIndicatorConfiguration().setFirstDelay(150);
            ui.getLoadingIndicatorConfiguration().setSecondDelay(600);
            ui.getLoadingIndicatorConfiguration().setThirdDelay(1500);
            ui.getPage().executeJs(A11Y_JS);
        });
    }
}
