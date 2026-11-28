#!/usr/bin/env python3
"""Perbaikan aksesibilitas (Axe Core) untuk proyek Cashflow.

Jalankan dari folder proyek (yang berisi pom.xml):   python apply_a11y_fix.py
Aman dijalankan berulang kali (yang sudah diubah dilewati).
"""
import glob
import os
import sys

if not os.path.exists("pom.xml"):
    sys.exit("Jalankan skrip ini dari folder proyek (yang ada pom.xml).")

views = glob.glob("src/main/java/org/delcom/*/framework/view")
if not views:
    sys.exit("Folder framework/view tidak ditemukan.")
V = views[0]
report = []


def edit(path, pairs):
    if not os.path.exists(path):
        report.append(f"[LEWAT]   {path} tidak ada")
        return
    with open(path, encoding="utf-8", newline="") as f:
        text = f.read()
    crlf = "\r\n" in text
    text = text.replace("\r\n", "\n")
    for old, new, marker in pairs:
        if marker in text:
            report.append(f"[SUDAH]   {os.path.basename(path)}: {marker[:50]!r}")
        elif old in text:
            text = text.replace(old, new, 1)
            report.append(f"[OK]      {os.path.basename(path)}: {old[:50]!r}")
        else:
            report.append(f"[GAGAL]   {os.path.basename(path)}: tidak menemukan {old[:60]!r}")
    if crlf:
        text = text.replace("\n", "\r\n")
    with open(path, "w", encoding="utf-8", newline="") as f:
        f.write(text)


ROLE = ('setSizeFull();',
        'setSizeFull();\n        getElement().setAttribute("role", "main");',
        'getElement().setAttribute("role", "main")')
H2_IMPORT = ('import com.vaadin.flow.component.html.H2;',
             'import com.vaadin.flow.component.html.H1;',
             'import com.vaadin.flow.component.html.H1;')
H2_USE = ('new H2(', 'new H1(', 'new H1(')

# 1. Setiap halaman: tepat satu <main> dan satu <h1>
for name in ["LoginView", "RegisterView", "ProfileView", "UsersView", "UserTransactionsView"]:
    edit(f"{V}/{name}.java", [ROLE, H2_IMPORT, H2_USE])

# 2. Layout: <header> (banner), <nav>, dan judul aplikasi BUKAN heading
edit(f"{V}/MainLayout.java", [
    ('import com.vaadin.flow.component.html.H1;',
     'import com.vaadin.flow.component.html.Header;\n'
     'import com.vaadin.flow.component.html.Nav;\n'
     'import com.vaadin.flow.component.html.Span;',
     'import com.vaadin.flow.component.html.Header;'),
    ('H1 title = new H1("Cashflow");', 'Span title = new Span("Cashflow");',
     'Span title = new Span("Cashflow");'),
    ('addToNavbar(header);',
     'Header banner = new Header(header);\n'
     '        banner.getStyle().set("width", "100%");\n'
     '        addToNavbar(banner);',
     'addToNavbar(banner);'),
    ('addToDrawer(nav);',
     'Nav navigation = new Nav(nav);\n'
     '        navigation.getElement().setAttribute("aria-label", "Menu utama");\n'
     '        addToDrawer(navigation);',
     'addToDrawer(navigation);'),
])

# 3. Dashboard: h1, main, dan label untuk ComboBox/pencarian
edit(f"{V}/FinanceView.java", [
    ROLE,
    ('import com.vaadin.flow.component.html.Div;',
     'import com.vaadin.flow.component.html.Div;\nimport com.vaadin.flow.component.html.H1;',
     'import com.vaadin.flow.component.html.H1;'),
    ('add(buildSummary(), buildToolbar(), grid);',
     'add(new H1("Catatan Keuangan"), buildSummary(), buildToolbar(), grid);',
     'new H1("Catatan Keuangan")'),
    ('typeFilter.setItems(TransactionTypeFilter.values());',
     'typeFilter.setLabel("Tipe");\n        typeFilter.setItems(TransactionTypeFilter.values());',
     'typeFilter.setLabel("Tipe");'),
    ('sort.setItems(SortOption.values());',
     'sort.setLabel("Urutkan");\n        sort.setItems(SortOption.values());',
     'sort.setLabel("Urutkan");'),
    ('search.setPlaceholder("Cari keterangan...");',
     'search.setLabel("Cari");\n        search.setPlaceholder("Cari keterangan...");',
     'search.setLabel("Cari");'),
])

# 4. CSS: ukuran h1 + gaya judul aplikasi
css = "src/main/resources/META-INF/resources/styles.css"
if os.path.exists(css):
    with open(css, encoding="utf-8", newline="") as f:
        c = f.read()
    if "Aksesibilitas" in c:
        report.append("[SUDAH]   styles.css")
    else:
        c += ("\n\n/* ===== Aksesibilitas: h1 per halaman ===== */\n"
              "[role=\"main\"] h1 {\n"
              "    font-size: var(--lumo-font-size-xl);\n"
              "    margin: 0 0 var(--lumo-space-s) 0;\n"
              "}\n"
              ".app-title {\n"
              "    font-size: var(--lumo-font-size-l);\n"
              "    font-weight: 600;\n"
              "    margin: 0;\n"
              "}\n")
        with open(css, "w", encoding="utf-8", newline="") as f:
            f.write(c)
        report.append("[OK]      styles.css")

# 5. Kompresi respons (membantu skor performa Lighthouse)
edit("src/main/resources/application.yaml", [
    ('server:\n  port:',
     'server:\n  compression:\n    enabled: true\n'
     '    mime-types: text/html,text/css,application/javascript,text/javascript,application/json,image/svg+xml\n'
     '    min-response-size: 1024\n  port:',
     'compression:'),
])


# 6. Elemen internal Vaadin (connection indicator) + <title> awal di HTML
edit(f"{V}/LoadingIndicatorInitListener.java", [
    ('public class LoadingIndicatorInitListener implements VaadinServiceInitListener {',
     'public class LoadingIndicatorInitListener implements VaadinServiceInitListener {\n\n'
     '    /** Elemen bawaan Vaadin ini ada di luar landmark; role=status membuatnya dianggap live region. */\n'
     '    private static final String A11Y_JS = """\n'
     '            const mark = () => document.querySelectorAll(\'vaadin-connection-indicator\')\n'
     '                .forEach(e => { if (e.getAttribute(\'role\') !== \'status\') e.setAttribute(\'role\', \'status\'); });\n'
     '            mark();\n'
     '            new MutationObserver(mark).observe(document.body, { childList: true });\n'
     '            """;',
     'A11Y_JS ='),
    ('event.getSource().addUIInitListener(',
     '// <title> bawaan agar tidak pernah kosong sebelum router Vaadin memasang judul halaman\n'
     '        event.addIndexHtmlRequestListener(response -> response.getDocument().title("Cashflow"));\n'
     '        event.getSource().addUIInitListener(',
     '.title("Cashflow")'),
    ('ui.getLoadingIndicatorConfiguration().setThirdDelay(1500);',
     'ui.getLoadingIndicatorConfiguration().setThirdDelay(1500);\n'
     '            ui.getPage().executeJs(A11Y_JS);',
     'executeJs(A11Y_JS)'),
])

print("\n".join(report))
if any(r.startswith("[GAGAL]") for r in report):
    print("\nAda yang GAGAL: kirim isi laporan ini ke Claude.")
else:
    print("\nSelesai. Lanjut: git add . && git commit && git push")
