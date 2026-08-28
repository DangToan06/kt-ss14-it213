package com.thi.controller;

import com.thi.model.Product;
import com.thi.repository.ProductRepository;
import java.util.Arrays;
import com.thi.service.ChatService;
import com.thi.service.RagIngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * ChatController — REST API endpoint cho Mini Project BloomGift.
 *
 * <p>Endpoints:
 * <ul>
 *   <li>POST /api/chat   — Gửi câu hỏi, nhận trả lời từ AI (RAG + @Tool).</li>
 *   <li>POST /api/ingest — Nạp tài liệu nội bộ vào PGVector (chạy 1 lần).</li>
 *   <li>GET  /api/products — Xem danh sách sản phẩm từ Supabase (verify DB connection).</li>
 * </ul>
 */
@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final RagIngestionService ragIngestionService;
    private final ProductRepository productRepository;

    /**
     * Phần 3 + 4: Chat endpoint — kết hợp RAG và @Tool.
     * Body: {"message": "câu hỏi của khách hàng"}
     */
    @PostMapping("/chat")
    public ResponseEntity<Map<String, String>> chat(@RequestBody Map<String, String> request) {
        String message = request.get("message");
        if (message == null || message.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Trường 'message' không được để trống."));
        }
        String response = chatService.chat(message);
        return ResponseEntity.ok(Map.of(
                "question", message,
                "answer", response
        ));
    }

    /**
     * Phần 2: Nạp tài liệu nội bộ vào PGVector.
     * Gọi 1 lần để khởi tạo dữ liệu RAG.
     * Có thể gọi lại khi có tài liệu mới.
     */
    @PostMapping("/ingest")
    public ResponseEntity<Map<String, String>> ingest() {
        log.info("[API] Bắt đầu nạp tài liệu vào PGVector...");
        String result = ragIngestionService.ingestDocuments();
        return ResponseEntity.ok(Map.of("result", result));
    }

    /**
     * Verify DB connection: xem danh sách sản phẩm từ Supabase.
     * Dùng để xác nhận @Tool có thể lấy dữ liệu đúng.
     */
    @GetMapping("/products")
    public ResponseEntity<List<Product>> getProducts() {
        List<Product> products = productRepository.findAll();
        log.info("[API] Lấy danh sách sản phẩm — tìm thấy {} sản phẩm.", products.size());
        return ResponseEntity.ok(products);
    }

    /**
     * Phần 1: Test @Tool trực tiếp với tên sản phẩm.
     * Ví dụ: GET /api/inventory?name=hoa hồng đỏ
     */
    @GetMapping("/inventory")
    public ResponseEntity<Map<String, Object>> checkInventory(@RequestParam String name) {
        var product = productRepository.findFirstByNameContainingIgnoreCase(name);
        if (product.isPresent()) {
            var p = product.get();
            return ResponseEntity.ok(Map.of(
                    "found", true,
                    "name", p.getName(),
                    "category", p.getCategory() != null ? p.getCategory() : "N/A",
                    "quantity", p.getQuantity(),
                    "price", p.getPrice()
            ));
        }
        return ResponseEntity.ok(Map.of("found", false, "message",
                "Không tìm thấy sản phẩm: " + name));
    }

    /**
     * Seed dữ liệu mẫu — tạo sản phẩm hoa vào Supabase để test @Tool tồn kho.
     * Gọi 1 lần: POST /api/seed
     */
    @PostMapping("/seed")
    public ResponseEntity<Map<String, Object>> seedProducts() {
        if (productRepository.count() > 0) {
            return ResponseEntity.ok(Map.of(
                    "message", "Dữ liệu đã tồn tại, không seed thêm.",
                    "count", productRepository.count()));
        }
        var products = Arrays.asList(
                createProduct("Hoa Hồng Đỏ", "Hoa tươi", 45, 250000, "Hoa hồng đỏ nhập khẩu cao cấp, bó 10 cành"),
                createProduct("Hoa Lan Hồ Điệp", "Hoa tươi", 12, 850000, "Lan hồ điệp trắng 2 cành, chậu mini"),
                createProduct("Hoa Ly Trắng", "Hoa tươi", 30, 180000, "Hoa ly trắng thơm, bó 5 bông"),
                createProduct("Hoa Hướng Dương", "Hoa tươi", 60, 120000, "Hoa hướng dương tươi, bó 5 cành"),
                createProduct("Hoa Cúc Vàng", "Hoa tươi", 80, 90000, "Cúc vàng tươi, bó 10 cành"),
                createProduct("Hộp Quà Chocolate", "Quà tặng", 25, 350000, "Hộp chocolate Bỉ kết hợp hoa hồng"),
                createProduct("Gấu Bông Ôm Hoa", "Quà tặng", 15, 280000, "Gấu bông 40cm kèm hoa hồng nhỏ"),
                createProduct("Hoa Hồng Hồng", "Hoa tươi", 0, 220000, "Hoa hồng hồng pastel — tạm hết hàng")
        );
        productRepository.saveAll(products);
        log.info("[Seed] Đã tạo {} sản phẩm mẫu.", products.size());
        return ResponseEntity.ok(Map.of("message", "Đã seed thành công!", "count", (long) products.size()));
    }

    private Product createProduct(String name, String category, int quantity, double price, String desc) {
        Product p = new Product();
        p.setName(name);
        p.setCategory(category);
        p.setQuantity(quantity);
        p.setPrice(price);
        p.setDescription(desc);
        return p;
    }
}
