package com.flipkart.product.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class CategoryRequest {

    @NotBlank(message = "Category name is required")
    @Size(min = 2, max = 120, message = "Category name must be between 2 and 120 characters")
    private String name;

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    private String description;

    private String imageUrl;

    private String parentId;

    @Min(value = 0, message = "Sort order cannot be negative")
    private Integer sortOrder;
}