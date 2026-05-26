package com.enterprise.api;

import com.enterprise.api.rest.controller.ProductController;
import com.enterprise.application.dto.response.PagedResponse;
import com.enterprise.application.dto.response.ProductResponse;
import com.enterprise.application.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean ProductService productService;

    @Test
    void list_shouldReturn200WithPage() throws Exception {
        ProductResponse product = ProductResponse.builder()
                .id(UUID.randomUUID())
                .name("Laptop")
                .price(BigDecimal.valueOf(999))
                .stock(10)
                .category("ELECTRONICS")
                .build();

        PagedResponse<ProductResponse> page = PagedResponse.<ProductResponse>builder()
                .content(List.of(product))
                .page(0).size(10).totalElements(1).totalPages(1).last(true)
                .build();

        given(productService.findAll(any(Pageable.class))).willReturn(page);

        mockMvc.perform(get("/products").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Laptop"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }
}
