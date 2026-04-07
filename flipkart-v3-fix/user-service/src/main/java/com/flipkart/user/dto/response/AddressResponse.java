package com.flipkart.user.dto.response;

import com.flipkart.user.entity.AddressType;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class AddressResponse {
    private String id;
    private String fullName;
    private String phoneNumber;
    private String addressLine1;
    private String addressLine2;
    private String landmark;
    private String city;
    private String state;
    private String country;
    private String pincode;
    private AddressType type;
    private Boolean isDefault;
    private LocalDateTime createdAt;
}
