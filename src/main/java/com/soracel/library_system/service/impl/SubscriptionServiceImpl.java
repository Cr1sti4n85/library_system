package com.soracel.library_system.service.impl;

import com.soracel.library_system.domain.SubscriptionStatus;
import com.soracel.library_system.exception.NotFoundException;
import com.soracel.library_system.exception.SubscriptionException;
import com.soracel.library_system.mapper.SubscriptionMapper;
import com.soracel.library_system.model.Subscription;
import com.soracel.library_system.model.SubscriptionPlan;
import com.soracel.library_system.model.User;
import com.soracel.library_system.payload.dto.SubscriptionDTO;
import com.soracel.library_system.payload.dto.UserDTO;
import com.soracel.library_system.payload.request.SubscriptionRequest;
import com.soracel.library_system.payments.*;
import com.soracel.library_system.repository.SubscriptionRepository;
import com.soracel.library_system.service.SubscriptionPlanService;
import com.soracel.library_system.service.SubscriptionService;
import com.soracel.library_system.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SubscriptionServiceImpl implements SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionPlanService  subscriptionPlanService;
    private final UserService userService;
    private final PaymentGateway paymentGateway;


    @Transactional
    public CheckoutSession subscribe(SubscriptionRequest request) {

        User currentUser = userService.getCurrentUserEntity();
        Subscription activeSub = subscriptionRepository
                                .findByUserIdAndIsActive(currentUser.getId(), true)
                                .orElse(null);
        if (activeSub != null) throw new SubscriptionException("Ya tienes una suscripción activa");

        SubscriptionPlan plan = subscriptionPlanService.getSubscriptionPlanById(request.getPlanId());

        Optional<Subscription> existingSub = subscriptionRepository.findByUserIdAndPlanIdAndStatus(
                currentUser.getId(),
                plan.getId(),
                SubscriptionStatus.PENDING);

        existingSub.ifPresent(subscriptionRepository::delete);

        Subscription subscription = SubscriptionMapper.toEntity(currentUser, plan);

        subscription.initializeSubscriptionFromPlan();
        Subscription newSub = subscriptionRepository.save(subscription);


        return paymentGateway.createSubscriptionCheckoutSession(currentUser.getId(),
                                                                newSub.getId(),
                                                                plan.getStripePriceId());

    }

    @Override
    public SubscriptionDTO getUserLatestSubscription() {
        UserDTO user = userService.getCurrentUser();
        Subscription subscription = subscriptionRepository
                .findByUserId(user.getId())
                .orElseThrow(() -> new NotFoundException("El usuario actual no tiene subscripciones."));
        return SubscriptionMapper.toDTO(subscription);
    }

    @Override
    public SubscriptionDTO cancelSubscription(Long subscriptionId, String reason) {

        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new NotFoundException("ID de subscripción incorrecto"));

        if (!subscription.getIsActive()){
            throw new SubscriptionException("La subscripción ya está inactiva");
        }

        subscription.setIsActive(false);
        subscription.setCancelledAt(LocalDateTime.now());
        subscription.setCancellationReason(reason);
        Subscription updatedSubscription =  subscriptionRepository.save(subscription);

        return SubscriptionMapper.toDTO(updatedSubscription);
    }

    @Override
    public void activateSubscription(Long subscriptionId, String customerId, String stripeSubscriptionId) {
        Subscription sub = subscriptionRepository
                .findByIdAndStatus(subscriptionId, SubscriptionStatus.PENDING)
                .orElseThrow(() -> new NotFoundException("No se encuentra la suscripción"));
        sub.setCustomerId(customerId);
        sub.setIsActive(true);
        sub.setStatus(SubscriptionStatus.ACTIVE);
        sub.setSubscriptionId(stripeSubscriptionId);
        subscriptionRepository.save(sub);
    }

    @Override
    public List<SubscriptionDTO> getAllSubscriptions(Pageable pageable) {

        List<Subscription> subscriptions = subscriptionRepository.findAll();
        return SubscriptionMapper.toDTOList(subscriptions);
    }

    @Override
    public void deactivateExpiredSubscriptions() {
        List<Subscription> expiredSubscriptions = subscriptionRepository
                                                    .findExpiredActiveSubscriptions(LocalDate.now());
        for (Subscription subscription : expiredSubscriptions) {
            subscription.setIsActive(false);
            subscriptionRepository.save(subscription);
        }
    }

    @Override
    public Subscription findByCustomerIdAndStatus(String customerId, SubscriptionStatus status) {
        return subscriptionRepository
                .findByCustomerIdAndStatus(customerId, SubscriptionStatus.ACTIVE)
                .orElseThrow(() -> new NotFoundException("El usuario actual no tiene subscripciones activas"));

    }

    @Override
    public Subscription findBySubscriptionId(String subscriptionId) {
        return subscriptionRepository.findBySubscriptionId(subscriptionId)
                .orElseThrow(() -> new SubscriptionException("El id de suscripción proporcionado es incorrecto"));
    }

}
