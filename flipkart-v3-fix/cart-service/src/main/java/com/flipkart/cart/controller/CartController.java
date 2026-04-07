package com.flipkart.cart.controller;

import com.flipkart.cart.dto.request.AddToCartRequest;
import com.flipkart.cart.dto.response.CartResponse;
import com.flipkart.cart.service.CartService;
import com.flipkart.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
@Tag(name = "Cart", description = "Shopping cart management")
public class CartController {

    private final CartService cartService;

    @GetMapping
    @Operation(summary = "Get current user's cart")
    public ResponseEntity<ApiResponse<CartResponse>> getCart(@RequestHeader("X-User-Id") String userId) {
        return ResponseEntity.ok(ApiResponse.success(cartService.getCart(userId)));
    }

    @PostMapping("/items")
    @Operation(summary = "Add item to cart")
    public ResponseEntity<ApiResponse<CartResponse>> addToCart(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody AddToCartRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Added to cart", cartService.addToCart(userId, request)));
    }

    @PatchMapping("/items/{itemId}")
    @Operation(summary = "Update item quantity in cart")
    public ResponseEntity<ApiResponse<CartResponse>> updateItem(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable String itemId,
            @RequestBody Map<String, Integer> body) {
        // BUG FIX: body.get("quantity") returns Integer (nullable). Auto-unboxing to int
        // throws NullPointerException if the key is absent from the request body.
        Integer qty = body.get("quantity");
        if (qty == null) {
            return ResponseEntity.badRequest().body(ApiResponse.error("'quantity' field is required"));
        }
        return ResponseEntity.ok(ApiResponse.success("Cart updated",
                cartService.updateCartItem(userId, itemId, qty)));
    }

    @DeleteMapping("/items/{itemId}")
    @Operation(summary = "Remove item from cart")
    public ResponseEntity<ApiResponse<CartResponse>> removeItem(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable String itemId) {
        return ResponseEntity.ok(ApiResponse.success("Item removed", cartService.removeFromCart(userId, itemId)));
    }

    @DeleteMapping
    @Operation(summary = "Clear entire cart")
    public ResponseEntity<ApiResponse<Void>> clearCart(@RequestHeader("X-User-Id") String userId) {
        cartService.clearCart(userId);
        return ResponseEntity.ok(ApiResponse.success("Cart cleared", null));
    }

    @GetMapping("/count")
    @Operation(summary = "Get total item count in cart (for badge)")
    public ResponseEntity<ApiResponse<Integer>> getCartCount(@RequestHeader("X-User-Id") String userId) {
        return ResponseEntity.ok(ApiResponse.success(cartService.getCartItemCount(userId)));
    }
}
