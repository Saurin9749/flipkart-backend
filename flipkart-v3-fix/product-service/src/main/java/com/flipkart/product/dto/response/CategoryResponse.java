package com.flipkart.product.dto.response;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class CategoryResponse {
    private String id;
    private String name;
    private String slug;
    private String description;
    private String imageUrl;
    private String parentId;
    private Integer level;
    private Boolean isActive;
    private Integer sortOrder;
    private List<CategoryResponse> subCategories;
}
