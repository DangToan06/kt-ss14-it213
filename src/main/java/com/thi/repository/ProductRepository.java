package com.thi.repository;

import com.thi.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Tìm sản phẩm theo tên (không phân biệt hoa thường, tìm kiếm chứa chuỗi).
     */
    Optional<Product> findFirstByNameContainingIgnoreCase(String name);

    /**
     * Tìm tất cả sản phẩm theo danh mục.
     */
    List<Product> findAllByCategoryIgnoreCase(String category);
}
