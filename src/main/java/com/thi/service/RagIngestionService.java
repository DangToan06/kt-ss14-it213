package com.thi.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * RagIngestionService — Phần 2 của Mini Project.
 * Chịu trách nhiệm đọc tài liệu nội bộ, chia chunk và nạp vào PGVector.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RagIngestionService {

    private final VectorStore vectorStore;

    /**
     * Nạp toàn bộ tài liệu nội bộ vào PGVector.
     * Bước 1: Đọc tài liệu bằng TikaDocumentReader.
     * Bước 2: Chia nhỏ thành chunks bằng TokenTextSplitter.
     * Bước 3: Nạp chunks vào VectorStore (PGVector) — Spring AI tự tạo embedding.
     */
    public String ingestDocuments() {
        List<Document> allDocuments = new ArrayList<>();

        // --- Đọc hướng dẫn bảo quản hoa ---
        try {
            var careGuideReader = new TikaDocumentReader(
                    new ClassPathResource("documents/flower_care_guide.txt"));
            List<Document> careGuides = careGuideReader.get();
            allDocuments.addAll(careGuides);
            log.info("[RAG Ingestion] Đọc flower_care_guide.txt — {} documents", careGuides.size());
        } catch (Exception e) {
            log.error("[RAG Ingestion] Lỗi đọc flower_care_guide.txt: {}", e.getMessage());
        }

        // --- Đọc chính sách BloomGift ---
        try {
            var policyReader = new TikaDocumentReader(
                    new ClassPathResource("documents/bloomgift_policy.md"));
            List<Document> policies = policyReader.get();
            allDocuments.addAll(policies);
            log.info("[RAG Ingestion] Đọc bloomgift_policy.md — {} documents", policies.size());
        } catch (Exception e) {
            log.error("[RAG Ingestion] Lỗi đọc bloomgift_policy.md: {}", e.getMessage());
        }

        if (allDocuments.isEmpty()) {
            log.warn("[RAG Ingestion] Không có tài liệu nào được đọc thành công.");
            return "Không có tài liệu nào được đọc. Kiểm tra lại đường dẫn file trong resources/documents/.";
        }

        // --- Chia nhỏ thành chunks ---
        // TokenTextSplitter mặc định: chunk ~800 tokens, overlap ~0
        TokenTextSplitter splitter = TokenTextSplitter.builder().build();
        List<Document> chunks = splitter.apply(allDocuments);
        log.info("[RAG Ingestion] Chia thành {} chunks từ {} documents. Bắt đầu nạp vào PGVector...",
                chunks.size(), allDocuments.size());

        // --- Nạp vào PGVector ---
        // Spring AI tự động gọi Embedding API và lưu vector vào bảng vector_store
        vectorStore.add(chunks);

        String result = String.format(
                "✅ Nạp thành công! Tổng: %d documents → %d chunks đã được embedding và lưu vào PGVector.",
                allDocuments.size(), chunks.size());
        log.info("[RAG Ingestion] {}", result);
        return result;
    }
}
