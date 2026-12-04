package com.solecraft.customer.service;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.address.repository.AddressRepository;
import com.solecraft.cart.dto.CartResponse;
import com.solecraft.cart.service.CartService;
import com.solecraft.common.util.SecurityUtils;
import com.solecraft.customer.dto.CustomerDashboardResponse;
import com.solecraft.exception.ResourceNotFoundException;
import com.solecraft.order.dto.OrderSummaryResponse;
import com.solecraft.order.entity.OrderStatus;
import com.solecraft.order.mapper.OrderMapper;
import com.solecraft.order.repository.OrderRepository;
import com.solecraft.user.entity.User;
import com.solecraft.user.repository.UserRepository;
import com.solecraft.wishlist.service.WishlistService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class CustomerDashboardService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final AddressRepository addressRepository;
    private final CartService cartService;
    private final WishlistService wishlistService;

    public CustomerDashboardResponse getDashboard() {
        String email = SecurityUtils.getCurrentUserEmail();
        User customer = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + email));

        long totalOrders = orderRepository.countByUserId(customer.getId());
        long delivered = orderRepository.countByUserIdAndOrderStatus(customer.getId(), OrderStatus.DELIVERED);
        long cancelled = orderRepository.countByUserIdAndOrderStatus(customer.getId(), OrderStatus.CANCELLED);
        long returned = orderRepository.countByUserIdAndOrderStatus(customer.getId(), OrderStatus.RETURNED);
        long active = Math.max(0, totalOrders - delivered - cancelled - returned);

        List<OrderSummaryResponse> recentOrders = orderRepository
                .findByUserId(customer.getId(), PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createdAt")))
                .getContent()
                .stream()
                .map(orderMapper::toSummaryResponse)
                .toList();

        CartResponse cart = cartService.getMyCart();
        int wishlistCount = wishlistService.getMyWishlist().getTotalItems();
        long addressCount = addressRepository.countByUserId(customer.getId());

        CustomerDashboardResponse response = new CustomerDashboardResponse();
        response.setTotalOrders(totalOrders);
        response.setActiveOrdersCount(active);
        response.setDeliveredOrdersCount(delivered);
        response.setWishlistCount(wishlistCount);
        response.setCartItemCount(cart.getTotalItems());
        response.setCartTotalQuantity(cart.getTotalQuantity());
        response.setCartSubtotal(cart.getSubtotal());
        response.setSavedAddressesCount(addressCount);
        response.setRecentOrders(recentOrders);
        return response;
    }
}
