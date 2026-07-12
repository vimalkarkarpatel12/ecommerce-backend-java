package com.ecommerce.ecommerce_backend.service;

import com.ecommerce.ecommerce_backend.dto.ProductDTO;
import com.ecommerce.ecommerce_backend.entity.Product;
import com.ecommerce.ecommerce_backend.mapper.ProductMapper;
import com.ecommerce.ecommerce_backend.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProductService {


    private final ProductRepository productRepository;

    // 🔹 Create Product
    public ProductDTO createProduct(ProductDTO dto) {
        Product product = ProductMapper.toEntity(dto);
        return ProductMapper.toDTO(
                productRepository.save(product)
        );
    }

    // 🔹 Get All Products (Pagination + Sorting)
    public Page<ProductDTO> getAllProducts(
            int page,
            int size,
            String sortBy
    ) {
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(sortBy).descending()
        );

        return productRepository.findAll(pageable)
                .map(ProductMapper::toDTO);
    }

    // 🔹 Search Products
    public Page<ProductDTO> searchProducts(
            String keyword,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size);

        return productRepository
                .findByNameContainingIgnoreCase(keyword, pageable)
                .map(ProductMapper::toDTO);
    }

    // 🔹 Get Product By ID
    @Cacheable("products")
    public ProductDTO getProductById(Long id){

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product Not found"));

        return ProductMapper.toDTO(product);

    }

    // 🔹 Update Product
    public ProductDTO updateProduct(Long id, ProductDTO dto){

        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product Not found"));

        existing.setName(dto.getName());
        existing.setDescription(dto.getDescription());
        existing.setPrice(dto.getPrice());
        existing.setStock(dto.getStock());
        existing.setImageUrl(dto.getImageUrl());

        return ProductMapper.toDTO(productRepository.save(existing));
    }

    // 🔹 Delete Product
    public void deleteProduct(Long id){

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        productRepository.delete(product);

    }


}
