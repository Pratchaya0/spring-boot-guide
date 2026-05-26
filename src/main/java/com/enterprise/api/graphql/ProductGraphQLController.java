package com.enterprise.api.graphql;

import com.enterprise.application.dto.request.CreateProductRequest;
import com.enterprise.application.dto.request.UpdateProductRequest;
import com.enterprise.application.dto.response.PagedResponse;
import com.enterprise.application.dto.response.ProductResponse;
import com.enterprise.application.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class ProductGraphQLController {

    private final ProductService productService;

    @QueryMapping
    public PagedResponse<ProductResponse> products(@Argument int page, @Argument int size) {
        return productService.findAll(PageRequest.of(page, size));
    }

    @QueryMapping
    public PagedResponse<ProductResponse> productsByCategory(
            @Argument String category, @Argument int page, @Argument int size) {
        return productService.findByCategory(category, PageRequest.of(page, size));
    }

    @QueryMapping
    public ProductResponse product(@Argument String id) {
        return productService.findById(UUID.fromString(id));
    }

    @QueryMapping
    public List<ProductResponse> searchProducts(@Argument String name) {
        return productService.search(name);
    }

    @MutationMapping
    public ProductResponse createProduct(@Argument Map<String, Object> input) {
        CreateProductRequest req = new CreateProductRequest();
        req.setName((String) input.get("name"));
        req.setDescription((String) input.get("description"));
        req.setPrice(new BigDecimal(input.get("price").toString()));
        req.setStock((Integer) input.get("stock"));
        req.setCategory((String) input.get("category"));
        return productService.create(req);
    }

    @MutationMapping
    public ProductResponse updateProduct(@Argument String id, @Argument Map<String, Object> input) {
        UpdateProductRequest req = new UpdateProductRequest();
        if (input.containsKey("name"))        req.setName((String) input.get("name"));
        if (input.containsKey("description")) req.setDescription((String) input.get("description"));
        if (input.containsKey("price"))       req.setPrice(new BigDecimal(input.get("price").toString()));
        if (input.containsKey("stock"))       req.setStock((Integer) input.get("stock"));
        if (input.containsKey("category"))    req.setCategory((String) input.get("category"));
        return productService.update(UUID.fromString(id), req);
    }

    @MutationMapping
    public boolean deleteProduct(@Argument String id) {
        productService.delete(UUID.fromString(id));
        return true;
    }
}
