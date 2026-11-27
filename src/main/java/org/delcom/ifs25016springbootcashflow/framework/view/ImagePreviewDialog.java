package org.delcom.ifs25016springbootcashflow.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;

/** Preview gambar: klik gambar = toggle zoom 1.0x <-> 1.8x; tombol Perkecil/Perbesar/Tutup di footer kanan. */
public class ImagePreviewDialog extends AppDialog {

    private static final double MIN = 1.0;
    private static final double MAX = 3.0;
    private static final double STEP = 0.2;
    private static final double TOGGLE = 1.8;

    private final Image image;
    private double zoom = MIN;

    public ImagePreviewDialog(String src, String title) {
        super(title);
        image = new Image(src, title);
        image.getStyle().set("max-width", "none").set("cursor", "zoom-in").set("display", "block").set("margin", "0 auto");
        image.addClickListener(e -> setZoom(zoom > MIN ? MIN : TOGGLE));

        Div box = new Div(image);
        box.getStyle().set("overflow", "auto").set("max-height", "65vh").set("max-width", "85vw");

        Button zoomOut = new Button("Perkecil", e -> setZoom(zoom - STEP));
        Button zoomIn = new Button("Perbesar", e -> setZoom(zoom + STEP));
        Button close = new Button("Tutup", e -> close());

        add(box);
        setWidth("min(90vw, 900px)");
        addFooterButtons(zoomOut, zoomIn, close);
        setZoom(MIN);
    }

    private void setZoom(double value) {
        zoom = Math.max(MIN, Math.min(MAX, value));
        image.setWidth(Math.round(zoom * 100) + "%");
        image.getStyle().set("cursor", zoom > MIN ? "zoom-out" : "zoom-in");
    }
}
