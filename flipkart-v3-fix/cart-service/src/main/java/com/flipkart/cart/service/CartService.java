package com.flipkart.cart.service;

import com.flipkart.cart.dto.request.AddToCartRequest;
import com.flipkart.cart.dto.response.CartResponse;

public interface CartService {
    CartResponse addToCart(String userId, AddToCartRequest request);
    CartResponse updateCartItem(String userId, String itemId, int quantity);
    CartResponse removeFromCart(String userId, String itemId);
    CartResponse getCart(String userId);
    void clearCart(String userId);
    int getCartItemCount(String userId);
}
