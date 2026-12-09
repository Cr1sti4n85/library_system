package com.soracel.library_system.controller;

import com.soracel.library_system.payload.dto.SubscriptionDTO;
import com.soracel.library_system.payments.CheckoutSession;
import com.soracel.library_system.payments.WebhookRequest;
import com.soracel.library_system.service.SubscriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;


@RestController
@RequiredArgsConstructor
@RequestMapping("/api/subscriptions")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @PostMapping
    public ResponseEntity<CheckoutSession> subscribe(@Valid @RequestBody SubscriptionDTO subscriptionDTO) {
        CheckoutSession session =  subscriptionService.subscribe(subscriptionDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(session);
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<SubscriptionDTO> getUsersLatestSubscription(@PathVariable Long userId) {
        SubscriptionDTO dto = subscriptionService.getUserLatestSubscription(userId);
        return ResponseEntity.status(HttpStatus.OK).body(dto);
    }


}
