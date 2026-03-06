package com.example.payment_service.controller;

import com.example.payment_service.client.OrderClient;
import com.example.payment_service.client.ProductClient;
import com.example.payment_service.dto.OrderDto;
import com.example.payment_service.dto.PaymentDto;
import com.example.payment_service.dto.ProductDto;
import com.example.payment_service.service.PaymentService;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final OrderClient orderClient;
    private final ProductClient productClient;

    public PaymentController(PaymentService paymentService,
                             OrderClient orderClient,
                             ProductClient productClient) {
        this.paymentService = paymentService;
        this.orderClient = orderClient;
        this.productClient = productClient;
    }

    // ---------------------- CRUD Operations ----------------------

    // Create a new payment
    @PostMapping
    public PaymentDto createPayment(@RequestBody PaymentDto dto) {
        return paymentService.createPayment(dto);
    }

    // Get payment by ID
    @GetMapping("/{id}")
    public PaymentDto getPayment(@PathVariable Long id) {
        return paymentService.getPaymentById(id);
    }

    // Get all payments
    @GetMapping
    public List<PaymentDto> getAllPayments() {
        return paymentService.getAllPayments();
    }

    // Update payment
    @PutMapping("/{id}")
    public PaymentDto updatePayment(@PathVariable Long id, @RequestBody PaymentDto dto) {
        return paymentService.updatePayment(id, dto);
    }

    // Delete payment
    @DeleteMapping("/{id}")
    public String deletePayment(@PathVariable Long id) {
        paymentService.deletePayment(id);
        return "Payment deleted successfully";
    }

    // ---------------------- External Service Calls ----------------------

    // Fetch Order info (via Feign + CircuitBreaker)
    @GetMapping("/order/{orderId}")
    @CircuitBreaker(name = "paymentService", fallbackMethod = "fallbackGetOrderById")
    public OrderDto getOrderById(@PathVariable Long orderId) {
        return orderClient.getOrderById(orderId);
    }

    // Fetch Product info (via Feign + CircuitBreaker)
    @GetMapping("/product/{productId}")
    @CircuitBreaker(name = "paymentService", fallbackMethod = "fallbackGetProductById")
    public ProductDto getProductById(@PathVariable Long productId) {
        return productClient.getProductById(productId);
    }

    // ---------------------- Fallback Methods ----------------------

    public OrderDto fallbackGetOrderById(Long orderId, Throwable throwable) {
        System.out.println("Fallback triggered for order id: " + orderId + " -> reason: " + throwable.getMessage());
        return new OrderDto(orderId, "Fallback Order", 1);
    }

    public ProductDto fallbackGetProductById(Long productId, Throwable throwable) {
        System.out.println("Fallback triggered for product id: " + productId + " -> reason: " + throwable.getMessage());
        return new ProductDto(productId, "Fallback Product", 0);
    }
}
