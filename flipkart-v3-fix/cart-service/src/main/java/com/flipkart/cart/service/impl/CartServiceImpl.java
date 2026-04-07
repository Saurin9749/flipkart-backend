package com.flipkart.cart.service.impl;

import com.flipkart.common.exception.BusinessException;
import com.flipkart.common.exception.ResourceNotFoundException;
import com.flipkart.cart.dto.request.AddToCartRequest;
import com.flipkart.cart.dto.response.CartResponse;
import com.flipkart.cart.entity.*;
import com.flipkart.cart.repository.*;
import com.flipkart.cart.service.CartService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;

    @Override
    @Transactional
    public CartResponse addToCart(String userId, AddToCartRequest request) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> Cart.builder().userId(userId).items(new ArrayList<>()).build());

        Optional<CartItem> existingItem = cart.getItems().stream()
                .filter(item -> item.getProductId().equals(request.getProductId()))
                .findFirst();

        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            // BUG FIX: No cap was enforced when incrementing an existing item quantity.
            // The updateCartItem() method caps at 10, but addToCart() did not — allowing
            // repeated add-to-cart calls to push quantity well over 10.
            int newQty = item.getQuantity() + request.getQuantity();
            if (newQty > 10) {
                throw new BusinessException("MAX_QUANTITY",
                        "Maximum quantity per item is 10. Current: " + item.getQuantity());
            }
            item.setQuantity(newQty);
        } else {
            if (cart.getItems().size() >= 20) {
                throw new BusinessException("CART_FULL", "Cart can have maximum 20 different items");
            }
            CartItem newItem = CartItem.builder()
                    .cart(cart)
                    .productId(request.getProductId())
                    .productName(request.getProductName())
                    .productImageUrl(request.getProductImageUrl())
                    .sellerId(request.getSellerId())
                    .brand(request.getBrand())
                    .quantity(request.getQuantity())
                    .unitPrice(request.getUnitPrice())
                    .mrp(request.getMrp())
                    .build();
            cart.getItems().add(newItem);
        }
        cart.setUpdatedAt(LocalDateTime.now());
        return mapToResponse(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public CartResponse updateCartItem(String userId, String itemId, int quantity) {
        Cart cart = getCartOrThrow(userId);
        CartItem item = cart.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("CartItem", "id", itemId));

        if (quantity <= 0) {
            cart.getItems().remove(item);
            cartItemRepository.delete(item);
        } else if (quantity > 10) {
            throw new BusinessException("MAX_QUANTITY", "Maximum quantity per item is 10");
        } else {
            item.setQuantity(quantity);
        }
        return mapToResponse(cartRepository.save(cart));
    }

    @Override
    @Transactional
    public CartResponse removeFromCart(String userId, String itemId) {
        Cart cart = getCartOrThrow(userId);
        cart.getItems().removeIf(item -> {
            if (item.getId().equals(itemId)) {
                cartItemRepository.delete(item);
                return true;
            }
            return false;
        });
        return mapToResponse(cartRepository.save(cart));
    }

    @Override
    public CartResponse getCart(String userId) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> Cart.builder().userId(userId).items(new ArrayList<>()).build());
        return mapToResponse(cart);
    }

    @Override
    @Transactional
    public void clearCart(String userId) {
        cartRepository.findByUserId(userId).ifPresent(cart -> {
            cart.getItems().clear();
            cartRepository.save(cart);
        });
    }

    @Override
    public int getCartItemCount(String userId) {
        return cartRepository.findByUserId(userId)
                .map(cart -> cart.getItems().stream().mapToInt(CartItem::getQuantity).sum())
                .orElse(0);
    }

    private Cart getCartOrThrow(String userId) {
        return cartRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart", "userId", userId));
    }

    private CartResponse mapToResponse(Cart cart) {
        List<CartResponse.CartItemResponse> items = cart.getItems().stream().map(item ->
                CartResponse.CartItemResponse.builder()
                        .id(item.getId())
                        .productId(item.getProductId())
                        .productName(item.getProductName())
                        .productImageUrl(item.getProductImageUrl())
                        .brand(item.getBrand())
                        .sellerId(item.getSellerId())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .mrp(item.getMrp())
                        .totalPrice(item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                        .build()
        ).collect(Collectors.toList());

        BigDecimal subtotal = items.stream()
                .map(CartResponse.CartItemResponse::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalMrp = items.stream()
                .map(i -> i.getMrp() != null
                        ? i.getMrp().multiply(BigDecimal.valueOf(i.getQuantity()))
                        : i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return CartResponse.builder()
                .userId(cart.getUserId())
                .items(items)
                .itemCount(items.size())
                .totalQuantity(items.stream().mapToInt(CartResponse.CartItemResponse::getQuantity).sum())
                .subtotal(subtotal)
                .totalMrp(totalMrp)
                .savings(totalMrp.subtract(subtotal))
                .build();
    }
}
