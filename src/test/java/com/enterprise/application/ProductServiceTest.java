package com.enterprise.application;

import com.enterprise.application.dto.request.CreateProductRequest;
import com.enterprise.application.dto.response.ProductResponse;
import com.enterprise.application.mapper.ProductMapper;
import com.enterprise.application.service.ProductService;
import com.enterprise.domain.entity.Product;
import com.enterprise.domain.exception.BusinessException;
import com.enterprise.domain.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock ProductRepository productRepository;
    @Mock ProductMapper productMapper;

    @InjectMocks ProductService productService;

    @Test
    void create_shouldSaveProduct_whenNameIsUnique() {
        CreateProductRequest req = new CreateProductRequest();
        req.setName("New Widget");
        req.setPrice(BigDecimal.TEN);
        req.setStock(100);
        req.setCategory("ELECTRONICS");

        Product entity = Product.builder().id(UUID.randomUUID()).name(req.getName()).build();
        ProductResponse response = ProductResponse.builder().name(req.getName()).build();

        given(productRepository.existsByNameIgnoreCase(req.getName())).willReturn(false);
        given(productMapper.toEntity(req)).willReturn(entity);
        given(productRepository.save(entity)).willReturn(entity);
        given(productMapper.toResponse(entity)).willReturn(response);

        ProductResponse result = productService.create(req);

        assertThat(result.getName()).isEqualTo("New Widget");
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void create_shouldThrowBusinessException_whenNameExists() {
        CreateProductRequest req = new CreateProductRequest();
        req.setName("Duplicate");
        req.setPrice(BigDecimal.ONE);
        req.setStock(5);
        req.setCategory("ELECTRONICS");

        given(productRepository.existsByNameIgnoreCase("Duplicate")).willReturn(true);

        assertThatThrownBy(() -> productService.create(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Duplicate");
    }
}
