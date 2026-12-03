package com.example.bookingsystem.resource.services.notification;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.reminders.enabled", havingValue = "true", matchIfMissing = true)
public class ReminderScheduler {

    private final ReminderService reminderService;

    @Scheduled(fixedDelayString = "${app.reminders.interval-ms:60000}",
            initialDelayString = "${app.reminders.initial-delay-ms:30000}")
    public void run() {
        try {
            reminderService.sendDueReminders();
        } catch (Exception ex) {
            log.warn("Reminder job failed: {}", ex.getMessage());
        }
    }
}
