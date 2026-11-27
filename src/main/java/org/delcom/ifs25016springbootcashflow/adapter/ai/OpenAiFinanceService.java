package org.delcom.ifs25016springbootcashflow.adapter.ai;

import org.delcom.ifs25016springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25016springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25016springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25016springbootcashflow.domain.repository.IFinanceAiService;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Adapter HTTP ke API OpenAI-compatible (POST {endpoint}/chat/completions). */
public class OpenAiFinanceService implements IFinanceAiService {

    static final String SYSTEM_PROMPT = "Anda adalah asisten pencatat keuangan. Ubah teks pengguna menjadi "
            + "daftar transaksi. Balas HANYA dengan JSON array tanpa teks lain. Setiap elemen berbentuk "
            + "{\"description\": string, \"amount\": bilangan bulat rupiah lebih dari 0, "
            + "\"type\": \"INCOME\" atau \"EXPENSE\"}.";

    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();

    public OpenAiFinanceService(String endpoint, String apiKey, String model) {
        this.endpoint = endpoint;
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public List<AiGeneratedTransaction> generateTransactions(String prompt) throws DomainException {
        if (isBlank(endpoint) || isBlank(apiKey) || isBlank(model)) {
            throw new DomainException("Konfigurasi OPENAI_ENDPOINT / OPENAI_KEY / OPENAI_MODEL belum diisi");
        }
        return parseResponse(post(buildRequest(prompt)));
    }

    String buildRequest(String prompt) {
        return "{\"model\":" + Json.quote(model) + ",\"temperature\":0.2,\"messages\":["
                + "{\"role\":\"system\",\"content\":" + Json.quote(SYSTEM_PROMPT) + "},"
                + "{\"role\":\"user\",\"content\":" + Json.quote(prompt) + "}]}";
    }

    /** Dipisah agar mudah di-override pada unit test (tanpa jaringan). */
    protected String post(String body) throws DomainException {
        String base = endpoint.replaceAll("/+$", "");
        HttpRequest request = HttpRequest.newBuilder(URI.create(base + "/chat/completions"))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new DomainException("Server AI membalas status " + response.statusCode());
            }
            return response.body();
        } catch (IOException e) {
            throw new DomainException("Gagal menghubungi server AI: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DomainException("Permintaan AI dibatalkan", e);
        }
    }

    @SuppressWarnings("unchecked")
    List<AiGeneratedTransaction> parseResponse(String response) throws DomainException {
        try {
            Map<String, Object> root = (Map<String, Object>) Json.parse(response);
            List<Object> choices = (List<Object>) root.get("choices");
            Map<String, Object> message = (Map<String, Object>) ((Map<String, Object>) choices.get(0)).get("message");
            String content = (String) message.get("content");
            int from = content.indexOf('[');
            int to = content.lastIndexOf(']');
            if (from < 0 || to < from) {
                throw new DomainException("Balasan AI bukan JSON array");
            }
            List<Object> raw = (List<Object>) Json.parse(content.substring(from, to + 1));
            List<AiGeneratedTransaction> result = new ArrayList<>();
            for (Object o : raw) {
                toTransaction((Map<String, Object>) o, result);
            }
            if (result.isEmpty()) {
                throw new DomainException("AI tidak menghasilkan transaksi yang valid");
            }
            return result;
        } catch (ClassCastException | NullPointerException | IndexOutOfBoundsException
                 | IllegalArgumentException e) {
            throw new DomainException("Format balasan AI tidak dikenali", e);
        }
    }

    /** Item yang tidak valid dilewati. */
    private static void toTransaction(Map<String, Object> item, List<AiGeneratedTransaction> out) {
        Object desc = item.get("description");
        Object amount = item.get("amount");
        Object type = item.get("type");
        if (!(desc instanceof String d) || d.isBlank() || !(type instanceof String t)) {
            return;
        }
        long value;
        if (amount instanceof Number n) {
            value = Math.round(n.doubleValue());
        } else if (amount instanceof String str && str.trim().matches("\\d+")) {
            value = Long.parseLong(str.trim());
        } else {
            return;
        }
        if (value <= 0) {
            return;
        }
        try {
            out.add(new AiGeneratedTransaction(d.trim(), value, TransactionType.valueOf(t.trim().toUpperCase())));
        } catch (IllegalArgumentException e) {
            // tipe tidak dikenal: lewati
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
