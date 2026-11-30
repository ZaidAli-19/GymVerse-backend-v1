package com.company.GymVerse.attendance.listener;

import com.company.GymVerse.attendance.dto.LiveAttendanceEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Relays committed {@link LiveAttendanceEvent} domain events to Kafka only after the tenant
 * database transaction commits, preserving per-tenant ordering via the {@code tenantDbName} key.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LiveAttendanceTransactionalRelay {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${gymverse.kafka.topics.live-attendance:attendance-events}")
    private String liveAttendanceTopic;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onLiveAttendanceEvent(final LiveAttendanceEvent event) {
        if (event == null || event.getTenantDbName() == null || event.getTenantDbName().isBlank()) {
            return;
        }
        String partitionKey = (event.getGymCode() != null && !event.getGymCode().isBlank())
                ? event.getGymCode()
                : event.getTenantDbName();
        try {
            kafkaTemplate.send(liveAttendanceTopic, partitionKey, event)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.warn("Failed to publish LiveAttendanceEvent to Kafka topic={} tenant={} memberId={}: {}",
                                    liveAttendanceTopic, event.getTenantDbName(), event.getMemberId(), ex.getMessage());
                        }
                    });
        } catch (Exception ex) {
            log.warn("Unable to dispatch LiveAttendanceEvent to Kafka topic={} tenant={} memberId={}: {}",
                    liveAttendanceTopic, event.getTenantDbName(), event.getMemberId(), ex.getMessage());
        }
    }
}
