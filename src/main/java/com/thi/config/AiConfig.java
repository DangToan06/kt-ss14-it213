package com.thi.config;

import com.thi.tool.InventoryTool;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AiConfig — Cấu hình ChatClient tích hợp đồng thời:
 * 1. QuestionAnswerAdvisor (RAG) — tự động tìm kiếm PGVector và đưa vào context.
 * 2. InventoryTool (@Tool) — AI chủ động gọi khi cần kiểm tra tồn kho thực tế.
 *
 * <p>Lưu ý: Project có 2 AI model trên classpath (OpenAI cho chat, Google GenAI cho embedding).
 * ChatClient được tạo tường minh từ OpenAiChatModel để tránh ambiguity.
 */
@Configuration
@RequiredArgsConstructor
public class AiConfig {

    private final InventoryTool inventoryTool;

    /**
     * ChatClient Bean sử dụng OpenAI (qua OpenRouter) cho chat.
     *
     * <p>QuestionAnswerAdvisor: Trước khi gửi prompt đến LLM, advisor tự động
     * similarity search trên PGVector (embedding bằng Google Gemini),
     * lấy top-K documents liên quan và đưa vào context (RAG pattern).
     *
     * <p>defaultTools: Đăng ký InventoryTool để LLM gọi checkInventory()
     * lấy số liệu tồn kho thực từ Supabase khi cần.
     */
    @Bean
    public ChatClient chatClient(OpenAiChatModel openAiChatModel, VectorStore vectorStore) {
        return ChatClient.builder(openAiChatModel)
                .defaultAdvisors(QuestionAnswerAdvisor.builder(vectorStore).build())
                .defaultTools(inventoryTool)
                .build();
    }
}
