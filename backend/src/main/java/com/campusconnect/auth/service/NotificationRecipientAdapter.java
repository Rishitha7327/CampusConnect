package com.campusconnect.auth.service;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import com.campusconnect.auth.port.notification.NotificationRecipient;
import com.campusconnect.auth.port.notification.NotificationRecipientPort;
import com.campusconnect.auth.repository.UserRepository;
import org.springframework.stereotype.Component;

@Component
public class NotificationRecipientAdapter implements NotificationRecipientPort {

    private final UserRepository userRepository;

    public NotificationRecipientAdapter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public Optional<NotificationRecipient> findRecipient(long userId) {
        return userRepository.findById(userId)
                .map(user -> new NotificationRecipient(
                        user.getUserId(), user.getName(), user.getEmail()));
    }

    @Override
    public Map<Long, NotificationRecipient> findRecipients(Collection<Long> userIds) {
        Map<Long, NotificationRecipient> recipients = new LinkedHashMap<>();
        userRepository.findAllById(userIds).forEach(user -> recipients.put(
                user.getUserId(),
                new NotificationRecipient(user.getUserId(), user.getName(), user.getEmail())));
        return Map.copyOf(recipients);
    }

    @Override
    public boolean exists(long userId) {
        return userRepository.existsById(userId);
    }
}
