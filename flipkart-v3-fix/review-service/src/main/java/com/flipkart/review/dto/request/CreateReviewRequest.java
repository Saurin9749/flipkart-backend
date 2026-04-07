package com.flipkart.review.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class CreateReviewRequest {
    @NotBlank private String productId;
    private String orderId;  // Optional - for verified purchase badge
    @NotNull @Min(1) @Max(5) private Integer rating;
    @Size(max = 100) private String title;
    @Size(max = 2000) private String content;
}
