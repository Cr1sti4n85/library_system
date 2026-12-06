package com.soracel.library_system.payments.events;

import com.soracel.library_system.domain.EventProcessingStatus;
import com.soracel.library_system.model.StripeEvent;
import com.soracel.library_system.repository.StripeEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class StripeEventScheduler {

    private final StripeEventProcessor eventProcessor;
    private final StripeEventRepository eventRepository;


    @Scheduled(fixedDelay = 20000)
    public void processEvents() {
        Pageable pageable = PageRequest.of(0, 10);
        List<StripeEvent> events = eventRepository
                .findByStatusOrderByPaymentStatus(pageable);

        for (StripeEvent event : events) {
            if (event.getStatus() == EventProcessingStatus.FAILED && event.getRetryCount() >= 2) {
                continue;
            }
            try {
                eventProcessor.processEvent(event.getStripeEventId());
            } catch (Exception ex) {
                log.error("Error procesando evento {}", event.getId(), ex);
                eventProcessor.markAsFailed(event.getId(), ex.getMessage());
            }
        }
    }
}
