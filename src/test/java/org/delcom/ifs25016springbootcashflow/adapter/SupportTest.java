package org.delcom.ifs25016springbootcashflow.adapter;

import static org.junit.jupiter.api.Assertions.*;

import org.delcom.ifs25016springbootcashflow.DotEnv;
import org.delcom.ifs25016springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25016springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25016springbootcashflow.domain.entity.*;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25016springbootcashflow.domain.exception.ValidationException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SupportTest {

    @TempDir
    Path tmp;

    @Test
    void presenterFormats() {
        FinancePresenter p = new FinancePresenter();
        assertEquals("Rp 1,000,000.00", p.formatMoney(1_000_000));
        assertEquals("Rp 0.00", p.formatMoney(0));
        assertEquals("Pemasukan", p.typeLabel(TransactionType.INCOME));
        assertEquals("Pengeluaran", p.typeLabel(TransactionType.EXPENSE));
        assertEquals("Semua tipe", p.filterLabel(TransactionTypeFilter.ALL));
        assertEquals("Pemasukan", p.filterLabel(TransactionTypeFilter.INCOME));
        assertEquals("Pengeluaran", p.filterLabel(TransactionTypeFilter.EXPENSE));
        assertEquals("-", p.formatDate(null));
        assertTrue(p.formatDate(LocalDateTime.of(2026, 3, 5, 14, 30)).contains("2026"));

        Transaction t = new Transaction(7, 1, "Gaji", 1_000_000, TransactionType.INCOME, null, LocalDateTime.now());
        assertEquals("[7] Gaji | Rp 1,000,000.00 | [Pemasukan]", p.formatTransaction(t));
        assertEquals("Saldo: Rp 4,975,000.00", p.formatBalance(new Balance(2, 5_000_000, 25_000)));
        assertTrue(p.messageAdded(t).contains("[7]"));
        assertEquals("Transaksi [7] dihapus", p.messageDeleted(7));
        assertEquals("3 transaksi dari AI berhasil disimpan", p.messageAiSaved(3));
    }

    @Test
    void fileStorage() throws Exception {
        FileStorage storage = new FileStorage(tmp.resolve("uploads").toString());
        String name = storage.store("Foto.PNG", new byte[]{1, 2, 3});
        assertTrue(name.endsWith(".png"));
        assertTrue(Files.exists(storage.directory().resolve(name)));

        assertThrows(ValidationException.class, () -> storage.store("a.png", null));
        assertThrows(ValidationException.class, () -> storage.store("a.png", new byte[0]));
        assertThrows(ValidationException.class, () -> storage.store("a.exe", new byte[]{1}));
        assertThrows(ValidationException.class, () -> storage.store("noext", new byte[]{1}));
        assertThrows(ValidationException.class, () -> storage.store(null, new byte[]{1}));

        Path blocker = Files.writeString(tmp.resolve("file"), "x");
        FileStorage broken = new FileStorage(blocker.resolve("sub").toString());
        assertThrows(DomainException.class, () -> broken.store("a.png", new byte[]{1}));
    }

    @Test
    void dotEnv() throws Exception {
        Path env = tmp.resolve(".env");
        Files.writeString(env, """
                # komentar
                CASHFLOW_T1=nilai
                CASHFLOW_T2 = "berkutip"
                CASHFLOW_T3='single'
                CASHFLOW_T4="
                =tanpa_kunci
                baris tanpa sama dengan

                """);
        System.setProperty("CASHFLOW_T1", "sudah-ada");
        DotEnv.load(env);
        assertEquals("sudah-ada", System.getProperty("CASHFLOW_T1")); // tidak menimpa
        assertEquals("berkutip", System.getProperty("CASHFLOW_T2"));
        assertEquals("single", System.getProperty("CASHFLOW_T3"));
        assertEquals("\"", System.getProperty("CASHFLOW_T4"));
        DotEnv.load(tmp.resolve("tidak-ada.env")); // tidak error
        DotEnv.load(tmp); // direktori bukan file biasa -> dilewati
        Path broken = Files.write(tmp.resolve("rusak.env"), new byte[]{(byte) 0xC3, 0x28}); // UTF-8 tidak valid
        assertThrows(IllegalStateException.class, () -> DotEnv.load(broken));
        assertDoesNotThrow((org.junit.jupiter.api.function.Executable) DotEnv::load); // .env di working dir (bila ada)
    }
}
