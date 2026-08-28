package com.thi.tool;

import com.thi.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

/**
 * InventoryTool — công cụ AI có thể gọi để kiểm tra tồn kho sản phẩm từ PostgreSQL (Supabase).
 * AI sẽ tự động gọi hàm này khi khách hỏi về số lượng tồn kho, tình trạng còn hàng.
 */
@Component
@RequiredArgsConstructor
public class InventoryTool {

    private final ProductRepository productRepository;

    /**
     * Kiểm tra số lượng tồn kho của một sản phẩm hoa hoặc quà tặng tại BloomGift.
     * AI gọi hàm này khi khách hỏi: "còn hàng không?", "tồn kho bao nhiêu?", "còn mấy bó?".
     *
     * @param productName Tên sản phẩm hoặc loại hoa cần kiểm tra, ví dụ: "hoa hồng đỏ", "hoa lan hồ điệp"
     * @return Thông tin tồn kho sản phẩm dạng text
     */
    @Tool(description = "Kiểm tra số lượng tồn kho thực tế của sản phẩm hoa hoặc quà tặng tại BloomGift từ cơ sở dữ liệu. " +
            "Gọi hàm này khi khách hàng hỏi về tình trạng còn hàng, số lượng tồn kho, còn bao nhiêu bó, " +
            "shop còn hàng không, hay muốn biết số lượng của một loại hoa cụ thể.")
    public String checkInventory(String productName) {
        return productRepository.findFirstByNameContainingIgnoreCase(productName)
                .map(product -> String.format(
                        "Sản phẩm: '%s' | Danh mục: %s | Tồn kho: %d đơn vị | Giá: %.0f VNĐ. %s",
                        product.getName(),
                        product.getCategory() != null ? product.getCategory() : "N/A",
                        product.getQuantity(),
                        product.getPrice(),
                        product.getQuantity() > 0
                                ? "Sản phẩm hiện còn hàng."
                                : "Sản phẩm hiện đã hết hàng."))
                .orElse(String.format(
                        "Không tìm thấy sản phẩm '%s' trong hệ thống BloomGift. " +
                        "Vui lòng liên hệ hotline để được tư vấn thêm.", productName));
    }
}
