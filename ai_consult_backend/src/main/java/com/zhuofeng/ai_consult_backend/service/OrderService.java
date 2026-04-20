package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.model.Order;
import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.repository.OrderRepository;
import com.zhuofeng.ai_consult_backend.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Slf4j
@Service
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    public List<Order> getOrdersByUserId(Long userId) {
        return orderRepository.findByUserIdOrderByOrderDateDesc(userId);
    }

    public Order getOrderById(Long id) {
        return orderRepository.findById(id).orElse(null);
    }

    @Transactional
    public Order createOrder(Order order) {
        Order saved = orderRepository.save(order);
        updateUserProfile(order.getUserId());
        return saved;
    }

    @Transactional
    public Order updateOrder(Long id, Order orderDetails) {
        Order order = orderRepository.findById(id).orElseThrow();
        order.setOrderNo(orderDetails.getOrderNo());
        order.setProductName(orderDetails.getProductName());
        order.setProductType(orderDetails.getProductType());
        order.setAmount(orderDetails.getAmount());
        order.setStatus(orderDetails.getStatus());
        order.setOrderDate(orderDetails.getOrderDate());
        order.setDescription(orderDetails.getDescription());
        Order saved = orderRepository.save(order);
        updateUserProfile(order.getUserId());
        return saved;
    }

    @Transactional
    public void deleteOrder(Long id) {
        Order order = orderRepository.findById(id).orElseThrow();
        Long userId = order.getUserId();
        orderRepository.deleteById(id);
        updateUserProfile(userId);
    }

    private void updateUserProfile(Long userId) {
        try {
            User user = userRepository.findById(userId).orElse(null);
            if (user == null) return;

            List<Order> orders = orderRepository.findByUserIdOrderByOrderDateDesc(userId);
            List<String> productNames = orders.stream()
                .filter(o -> "completed".equals(o.getStatus()) || "active".equals(o.getStatus()))
                .map(Order::getProductName)
                .limit(10)
                .toList();

            Map<String, Object> profileMap = new HashMap<>();
            if (user.getProfile() != null && !user.getProfile().isEmpty()) {
                try {
                    profileMap = objectMapper.readValue(user.getProfile(), Map.class);
                } catch (Exception e) {
                    log.warn("解析用户画像失败: {}", e.getMessage());
                }
            }
            profileMap.put("recent_products", productNames);
            user.setProfile(objectMapper.writeValueAsString(profileMap));
            userRepository.save(user);
        } catch (Exception e) {
            log.error("更新用户画像失败: {}", e.getMessage());
        }
    }
}
