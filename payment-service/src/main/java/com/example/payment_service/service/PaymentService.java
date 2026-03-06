package com.example.payment_service.service;

import com.example.payment_service.dto.OrderDto;
import com.example.payment_service.dto.PaymentDto;
import com.example.payment_service.dto.ProductDto;
import com.example.payment_service.model.Payment;
import com.example.payment_service.repository.PaymentRepository;
import com.example.payment_service.client.OrderClient;
import com.example.payment_service.client.ProductClient;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderClient orderClient;
    private final ProductClient productClient;

    public PaymentService(PaymentRepository paymentRepository,
                          OrderClient orderClient,
                          ProductClient productClient) {
        this.paymentRepository = paymentRepository;
        this.orderClient = orderClient;
        this.productClient = productClient;
    }

    // ---------------------- CRUD Operations ----------------------

    public PaymentDto createPayment(PaymentDto dto) {
        // Generate orderId automatically (example using timestamp)
        Long generatedOrderId = System.currentTimeMillis();

        Payment payment = new Payment(generatedOrderId, dto.getAmount(),
                dto.getStatus() != null ? dto.getStatus() : "PENDING");

        Payment saved = paymentRepository.save(payment);

        return mapToDto(saved);
    }


    public PaymentDto updatePayment(Long id, PaymentDto dto) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found with id " + id));
        payment.setOrderId(dto.getOrderId());
        payment.setAmount(dto.getAmount());
        payment.setStatus(dto.getStatus());
        Payment updated = paymentRepository.save(payment);
        return mapToDto(updated);
    }

    public PaymentDto getPaymentById(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found with id " + id));
        return mapToDto(payment);
    }

    public PaymentDto getPaymentByOrderId(Long orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId);
        if (payment == null) {
            throw new RuntimeException("Payment not found for orderId " + orderId);
        }
        return mapToDto(payment);
    }

    public List<PaymentDto> getAllPayments() {
        return paymentRepository.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    public void deletePayment(Long id) {
        paymentRepository.deleteById(id);
    }

    // ---------------------- External Service Calls ----------------------

    @CircuitBreaker(name = "paymentService", fallbackMethod = "fallbackGetOrderById")
    public OrderDto getOrderById(Long orderId) {
        return orderClient.getOrderById(orderId);
    }

    @CircuitBreaker(name = "paymentService", fallbackMethod = "fallbackGetProductById")
    public ProductDto getProductById(Long productId) {
        return productClient.getProductById(productId);
    }

    // ---------------------- Fallbacks ----------------------

    public OrderDto fallbackGetOrderById(Long orderId, Throwable throwable) {
        System.out.println("Fallback triggered for orderId " + orderId + ": " + throwable.getMessage());
        return new OrderDto(orderId, "Fallback Order", 1);
    }

    public ProductDto fallbackGetProductById(Long productId, Throwable throwable) {
        System.out.println("Fallback triggered for productId " + productId + ": " + throwable.getMessage());
        return new ProductDto(productId, "Fallback Product", 0);
    }

    // ---------------------- Business Logic ----------------------

    public PaymentDto processPayment(PaymentDto dto) {
        Payment payment = paymentRepository.findByOrderId(dto.getOrderId());
        if (payment == null) {
            payment = new Payment(dto.getOrderId(), dto.getAmount(), dto.getStatus());
        } else {
            payment.setAmount(dto.getAmount());
            payment.setStatus("PENDING");
        }

        if (dto.getAmount() < 1000) {
            payment.setStatus("SUCCESS");
        } else {
            payment.setStatus("FAILED");
        }

        Payment saved = paymentRepository.save(payment);
        return mapToDto(saved);
    }

    // ---------------------- Mapper ----------------------
    private PaymentDto mapToDto(Payment payment) {
        return new PaymentDto(payment.getId(),payment.getOrderId(), payment.getAmount(), payment.getStatus());
    }
}
