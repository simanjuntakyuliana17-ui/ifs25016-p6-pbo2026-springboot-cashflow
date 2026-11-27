package org.delcom.ifs25016springbootcashflow.adapter;

import static org.junit.jupiter.api.Assertions.*;

import org.delcom.ifs25016springbootcashflow.adapter.ai.InMemoryFinanceAiService;
import org.delcom.ifs25016springbootcashflow.adapter.ai.OpenAiFinanceService;
import org.delcom.ifs25016springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25016springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tidak memanggil server AI nyata: memakai HttpServer lokal / stub. */
class AiAdapterTest {

    private static String wrap(String content) {
        String escaped = content.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
        return "{\"choices\":[{\"message\":{\"content\":\"" + escaped + "\"}}]}";
    }

    /** Subclass yang tidak memakai jaringan. */
    private static OpenAiFinanceService fake(String response) {
        return new OpenAiFinanceService("http://x", "k", "m") {
            @Override
            protected String post(String body) {
                assertTrue(body.contains("\"model\":\"m\""));
                return response;
            }
        };
    }

    @Test
    void parsesValidAndSkipsInvalidItems() throws Exception {
        String content = "Hasil:\n```json\n[{\"description\":\"Gaji\",\"amount\":5000000,\"type\":\"income\"},"
                + "{\"description\":\"Kopi\",\"amount\":\"15000\",\"type\":\"EXPENSE\"},"
                + "{\"description\":\"Desimal\",\"amount\":1500.6,\"type\":\"EXPENSE\"},"
                + "{\"description\":\"Negatif\",\"amount\":-1,\"type\":\"EXPENSE\"},"
                + "{\"description\":\"\",\"amount\":5,\"type\":\"EXPENSE\"},"
                + "{\"description\":\"TipeAneh\",\"amount\":5,\"type\":\"LAIN\"},"
                + "{\"description\":\"AmountTeks\",\"amount\":\"abc\",\"type\":\"EXPENSE\"},"
                + "{\"description\":\"TanpaTipe\",\"amount\":5}]\n```";
        List<AiGeneratedTransaction> items = fake(wrap(content)).generateTransactions("apa saja");
        assertEquals(3, items.size());
        assertEquals(TransactionType.INCOME, items.get(0).type());
        assertEquals(15_000, items.get(1).amount());
        assertEquals(1501, items.get(2).amount());
    }

    @Test
    void rejectsBadResponses() {
        assertThrows(DomainException.class, () -> fake("{\"x\":1}").generateTransactions("p"));
        assertThrows(DomainException.class, () -> fake("bukan json").generateTransactions("p"));
        assertThrows(DomainException.class, () -> fake(wrap("tanpa array")).generateTransactions("p"));
        assertThrows(DomainException.class, () -> fake(wrap("[]")).generateTransactions("p"));
        assertThrows(DomainException.class, () -> fake(wrap("[1]")).generateTransactions("p"));
        assertThrows(DomainException.class, () -> fake(wrap("[{\"description\":\"x\",\"amount\":-1,\"type\":\"INCOME\"}]")).generateTransactions("p"));
        assertThrows(DomainException.class, () -> fake("{\"choices\":[]}").generateTransactions("p"));
    }

    @Test
    void requiresConfiguration() {
        assertThrows(DomainException.class, () -> new OpenAiFinanceService("", "k", "m").generateTransactions("p"));
        assertThrows(DomainException.class, () -> new OpenAiFinanceService("e", null, "m").generateTransactions("p"));
        assertThrows(DomainException.class, () -> new OpenAiFinanceService("e", "k", " ").generateTransactions("p"));
        assertThrows(DomainException.class, () -> new OpenAiFinanceService(null, "k", "m").generateTransactions("p"));
    }

    @Test
    void realHttpRoundTrip() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        String ok = wrap("[{\"description\":\"Kopi \\\"susu\\\"\",\"amount\":18000,\"type\":\"EXPENSE\"}]");
        server.createContext("/api/v1/chat/completions", ex -> {
            String auth = ex.getRequestHeaders().getFirst("Authorization");
            byte[] body = (auth.equals("Bearer secret") ? ok : "{}").getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(auth.equals("Bearer secret") ? 200 : 401, body.length);
            ex.getResponseBody().write(body);
            ex.close();
        });
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort() + "/api/v1///";
            var items = new OpenAiFinanceService(base, "secret", "m").generateTransactions("kopi susu 18 ribu");
            assertEquals("Kopi \"susu\"", items.get(0).description());
            DomainException denied = assertThrows(DomainException.class,
                    () -> new OpenAiFinanceService(base, "salah", "m").generateTransactions("x"));
            assertTrue(denied.getMessage().contains("401"));

            Thread.currentThread().interrupt(); // HttpClient.send langsung melempar InterruptedException
            assertThrows(DomainException.class,
                    () -> new OpenAiFinanceService(base, "secret", "m").generateTransactions("x"));
            assertTrue(Thread.interrupted(), "flag interrupt harus dipulihkan");
        } finally {
            server.stop(0);
        }
        // server sudah mati -> kegagalan koneksi dibungkus DomainException
        String dead = "http://127.0.0.1:" + server.getAddress().getPort() + "/api/v1";
        assertThrows(DomainException.class, () -> new OpenAiFinanceService(dead, "k", "m").generateTransactions("x"));
    }

    @Test
    void inMemoryStubIsDeterministic() {
        var stub = new InMemoryFinanceAiService();
        assertEquals(2, stub.generateTransactions("a").size());
        assertEquals("a", stub.lastPrompt());
    }

    @Test
    void jsonEdgeCasesThroughParser() throws Exception {
        String content = "[{\"description\":\"tab\\tbaris\\nbaru \\u0041 \\/\",\"amount\":1e3,\"type\":\"INCOME\",\"extra\":{\"a\":[true,false,null,{}]}}]";
        var items = fake(wrap(content)).generateTransactions("p");
        assertEquals(1000, items.get(0).amount());
        assertTrue(items.get(0).description().contains("A"));
        // karakter kontrol & escape saat membangun request
        assertDoesNotThrow(() -> new OpenAiFinanceService("http://x", "k", "m") {
            @Override
            protected String post(String body) {
                assertTrue(body.contains("\\u0001"));
                assertTrue(body.contains("\\\"q\\\""));
                return wrap("[{\"description\":\"x\",\"amount\":1,\"type\":\"INCOME\"}]");
            }
        }.generateTransactions("\u0001 \"q\" \\ \r"));
        for (String bad : new String[]{"{\"choices\":[{\"message\":{\"content\":\"[\"}}] } x", "{\"a\"", "{\"a\":}", "[1,", "\"abc", "{\"a\":1,}"}) {
            assertThrows(DomainException.class, () -> fake(bad).generateTransactions("p"));
        }
    }
}
