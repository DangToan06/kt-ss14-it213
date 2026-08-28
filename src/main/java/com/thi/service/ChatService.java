package com.thi.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * ChatService — Phần 3 + Phần 4 của Mini Project.
 *
 * <p>Luồng xử lý cho mỗi câu hỏi:
 * <ol>
 *   <li>QuestionAnswerAdvisor (cấu hình trong AiConfig) tự động similarity search PGVector
 *       → lấy các đoạn tài liệu liên quan → đưa vào context prompt (RAG).</li>
 *   <li>Nếu câu hỏi liên quan đến tồn kho, LLM tự quyết định gọi InventoryTool.checkInventory()
 *       → lấy số liệu thực từ Supabase PostgreSQL (@Tool).</li>
 *   <li>LLM tổng hợp context từ RAG + kết quả @Tool → trả lời đầy đủ cho khách hàng.</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatClient chatClient;

    /**
     * Xử lý câu hỏi từ khách hàng.
     * ChatClient đã được tích hợp QuestionAnswerAdvisor (RAG) và InventoryTool (@Tool).
     *
     * @param userMessage Câu hỏi của khách hàng
     * @return Câu trả lời từ AI
     */
    public String chat(String userMessage) {
        log.info("[Chat] Nhận câu hỏi: {}", userMessage);

        String response = chatClient.prompt()
                .system("""
                        Bạn là trợ lý AI thông minh của BloomGift — shop hoa và quà tặng trực tuyến uy tín.
                        
                        Nhiệm vụ của bạn:
                        1. Trả lời câu hỏi về bảo quản hoa, chính sách vận chuyển, đổi trả dựa vào TÀI LIỆU NỘI BỘ được cung cấp trong ngữ cảnh (RAG). Chỉ sử dụng thông tin có trong tài liệu, không bịa đặt.
                        2. Khi khách hỏi về tồn kho, số lượng còn hàng — gọi công cụ kiểm tra tồn kho để lấy số liệu thực tế.
                        3. Kết hợp cả hai nguồn thông tin khi cần thiết.
                        
                        Phong cách: Thân thiện, chuyên nghiệp, trả lời bằng tiếng Việt.
                        Nếu không có thông tin, hãy thành thật nói không biết và hướng dẫn khách liên hệ hotline.
                        """)
                .user(userMessage)
                .call()
                .content();

        log.info("[Chat] Trả lời: {}", response);
        return response;
    }
}
