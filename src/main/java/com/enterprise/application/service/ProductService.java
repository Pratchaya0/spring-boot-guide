package com.enterprise.application.service;

import com.enterprise.application.dto.request.CreateProductRequest;
import com.enterprise.application.dto.request.UpdateProductRequest;
import com.enterprise.application.dto.response.PagedResponse;
import com.enterprise.application.dto.response.ProductResponse;
import com.enterprise.application.mapper.ProductMapper;
import com.enterprise.domain.entity.Product;
import com.enterprise.domain.exception.BusinessException;
import com.enterprise.domain.exception.ResourceNotFoundException;
import com.enterprise.domain.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    public PagedResponse<ProductResponse> findAll(Pageable pageable) {
        Page<ProductResponse> page = productRepository.findAll(pageable)
                .map(productMapper::toResponse);
        return PagedResponse.from(page);
    }

    public PagedResponse<ProductResponse> findByCategory(String category, Pageable pageable) {
        Page<ProductResponse> page = productRepository.findByCategory(category, pageable)
                .map(productMapper::toResponse);
        return PagedResponse.from(page);
    }

    public ProductResponse findById(UUID id) {
        return productMapper.toResponse(getProductOrThrow(id));
    }

    public List<ProductResponse> search(String name) {
        return productRepository.findByNameContainingIgnoreCase(name)
                .stream()
                .map(productMapper::toResponse)
                .toList();
    }

    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        if (productRepository.existsByNameIgnoreCase(request.getName())) {
            throw new BusinessException("Product already exists with name: " + request.getName());
        }
        Product product = productMapper.toEntity(request);
        Product saved = productRepository.save(product);
        log.info("Created product id={} name={}", saved.getId(), saved.getName());
        return productMapper.toResponse(saved);
    }

    @Transactional
    public ProductResponse update(UUID id, UpdateProductRequest request) {
        Product product = getProductOrThrow(id);
        productMapper.updateEntity(request, product);
        Product saved = productRepository.save(product);
        log.info("Updated product id={}", saved.getId());
        return productMapper.toResponse(saved);
    }

    @Transactional
    public void delete(UUID id) {
        Product product = getProductOrThrow(id);
        productRepository.delete(product);
        log.info("Deleted product id={}", id);
    }

    // Package-visible so OrderService can call within the same transaction
    Product getProductOrThrow(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }
}
