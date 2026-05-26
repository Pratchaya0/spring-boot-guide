package com.enterprise.application.mapper;

import com.enterprise.application.dto.request.CreateProductRequest;
import com.enterprise.application.dto.request.UpdateProductRequest;
import com.enterprise.application.dto.response.ProductResponse;
import com.enterprise.domain.entity.Product;
import org.mapstruct.*;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface ProductMapper {

    Product toEntity(CreateProductRequest request);

    ProductResponse toResponse(Product product);

    // Only updates non-null fields — perfect for PATCH-style updates
    void updateEntity(UpdateProductRequest request, @MappingTarget Product product);
}
