package com.thi.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * GeminiEmbeddingModel — Custom EmbeddingModel gọi Google Gemini REST API trực tiếp.
 *
 * <p>Thay thế OpenAiEmbeddingModel (bị từ chối vì OpenRouter không hỗ trợ embedding endpoint).
 * Gọi: https://generativelanguage.googleapis.com/v1beta/models/text-embedding-004:embedContent
 * Model text-embedding-004 trả về 768 chiều.
 *
 * <p>@Primary đảm bảo bean này được ưu tiên dùng cho PgVectorStore thay vì OpenAiEmbeddingModel.
 */
@Slf4j
@Primary
@Component
public class GeminiEmbeddingModel implements EmbeddingModel {

    private static final String GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta";
    private static final String EMBEDDING_MODEL = "text-embedding-004";
    private static final int DIMENSIONS = 768;

    private final String apiKey;
    private final RestClient restClient;

    public GeminiEmbeddingModel(@Value("${spring.ai.google.genai.api-key}") String apiKey) {
        this.apiKey = apiKey;
        this.restClient = RestClient.builder()
                .baseUrl(GEMINI_BASE_URL)
                .defaultHeader("Content-Type", "application/json")
                .build();
        log.info("[GeminiEmbedding] Initialized with model: {}, dimensions: {}", EMBEDDING_MODEL, DIMENSIONS);
    }

    /**
     * Tạo embedding cho danh sách texts — được gọi bởi VectorStore khi ingest và search.
     */
    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        List<String> texts = request.getInstructions();
        List<Embedding> embeddings = new ArrayList<>();
        for (int i = 0; i < texts.size(); i++) {
            float[] vector = embedText(texts.get(i));
            embeddings.add(new Embedding(vector, i));
        }
        log.debug("[GeminiEmbedding] Embedded {} texts.", texts.size());
        return new EmbeddingResponse(embeddings);
    }

    /**
     * Tạo embedding cho một đoạn văn bản — được gọi trong similarity search.
     */
    @Override
    public float[] embed(String text) {
        return embedText(text);
    }

    /** Số chiều của vector embedding (text-embedding-004 = 768). */
    @Override
    public int dimensions() {
        return DIMENSIONS;
    }

    /**
     * Gọi Google Gemini Embedding REST API.
     * Endpoint: POST /v1beta/models/text-embedding-004:embedContent?key={apiKey}
     */
    @SuppressWarnings("unchecked")
    private float[] embedText(String text) {
        var requestBody = Map.of(
                "content", Map.of(
                        "parts", List.of(Map.of("text", text))
                )
        );

        Map<String, Object> response = restClient.post()
                .uri("/models/{model}:embedContent?key={key}", EMBEDDING_MODEL, apiKey)
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        Map<String, Object> embeddingData = (Map<String, Object>) response.get("embedding");
        List<Number> values = (List<Number>) embeddingData.get("values");

        float[] vector = new float[values.size()];
        for (int i = 0; i < values.size(); i++) {
            vector[i] = values.get(i).floatValue();
        }
        return vector;
    }
}
