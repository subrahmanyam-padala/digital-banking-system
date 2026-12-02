package com.bankcore.notification.service;

import com.bankcore.identity.domain.User;
import com.bankcore.notification.domain.Notification;
import com.bankcore.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void notifyTransferCompleted(User user, String transferReference, BigDecimal amount, String currency) {
        String title = "Transfer Completed";
        String message = String.format("Transfer %s for %s %s has been completed.",
                transferReference, amount.stripTrailingZeros().toPlainString(), currency);
        notificationRepository.save(new Notification(user, title, message));
    }

    @Transactional(readOnly = true)
    public List<Notification> getMyNotifications(String authenticatedEmail) {
        return notificationRepository.findTop50ByUserEmailOrderByCreatedAtDesc(authenticatedEmail);
    }
}
