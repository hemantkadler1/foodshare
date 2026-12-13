package com.foodshare.notification;

import com.foodshare.common.BusinessException;
import com.foodshare.common.PagedResponse;
import com.foodshare.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceRepository preferenceRepository;
    private final UserRepository userRepository;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailHost;

    public NotificationService(NotificationRepository notificationRepository,
                               NotificationPreferenceRepository preferenceRepository,
                               UserRepository userRepository,
                               ObjectProvider<JavaMailSender> mailSenderProvider,
                               @Value("${spring.mail.host:}") String mailHost) {
        this.notificationRepository = notificationRepository;
        this.preferenceRepository = preferenceRepository;
        this.userRepository = userRepository;
        this.mailSenderProvider = mailSenderProvider;
        this.mailHost = mailHost;
    }

    public record NotificationDto(
            Long id, String title, String message, String type,
            String referenceType, Long referenceId, boolean read, Instant createdAt
    ) {}

    public record PreferenceDto(
            boolean inAppEnabled, boolean pushEnabled, boolean emailEnabled,
            boolean bookingReminders, boolean surplusAlerts
    ) {}

    @Transactional
    public void notifyUser(Long userId, Long collegeId, String title, String message,
                           String type, String referenceType, Long referenceId) {
        NotificationPreference pref = preferenceRepository.findByUserId(userId).orElseGet(() -> {
            NotificationPreference p = new NotificationPreference();
            p.setUserId(userId);
            return p;
        });

        if (pref.isInAppEnabled()) {
            Notification n = new Notification();
            n.setUserId(userId);
            n.setCollegeId(collegeId);
            n.setTitle(title);
            n.setMessage(message);
            n.setType(type);
            n.setReferenceType(referenceType);
            n.setReferenceId(referenceId);
            notificationRepository.save(n);
        }

        if (pref.isEmailEnabled() && mailHost != null && !mailHost.isBlank()) {
            JavaMailSender sender = mailSenderProvider.getIfAvailable();
            if (sender != null) {
                userRepository.findById(userId).ifPresent(user -> {
                    try {
                        SimpleMailMessage mail = new SimpleMailMessage();
                        mail.setTo(user.getEmail());
                        mail.setSubject("[FOODSHARE] " + title);
                        mail.setText(message);
                        sender.send(mail);
                    } catch (Exception ex) {
                        log.warn("Failed to send email notification to {}: {}", user.getEmail(), ex.getMessage());
                    }
                });
            }
        }
    }

    @Transactional(readOnly = true)
    public PagedResponse<NotificationDto> getMyNotifications(Long userId, int page, int size) {
        Page<Notification> p = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size));
        List<NotificationDto> items = p.getContent().stream()
                .map(n -> new NotificationDto(n.getId(), n.getTitle(), n.getMessage(),
                        n.getType(), n.getReferenceType(), n.getReferenceId(), n.isRead(), n.getCreatedAt()))
                .toList();
        return new PagedResponse<>(items, p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages(), p.isLast());
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markAsRead(Long userId, Long notificationId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new BusinessException("Notification not found", HttpStatus.NOT_FOUND));
        if (!n.getUserId().equals(userId)) {
            throw new BusinessException("Forbidden", HttpStatus.FORBIDDEN);
        }
        n.setRead(true);
        notificationRepository.save(n);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> unread = notificationRepository.findByUserIdAndReadFalse(userId);
        unread.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(unread);
    }

    @Transactional(readOnly = true)
    public PreferenceDto getPreferences(Long userId) {
        NotificationPreference p = preferenceRepository.findByUserId(userId).orElseGet(() -> {
            NotificationPreference def = new NotificationPreference();
            def.setUserId(userId);
            return def;
        });
        return new PreferenceDto(p.isInAppEnabled(), p.isPushEnabled(), p.isEmailEnabled(),
                p.isBookingReminders(), p.isSurplusAlerts());
    }

    @Transactional
    public PreferenceDto updatePreferences(Long userId, PreferenceDto dto) {
        NotificationPreference p = preferenceRepository.findByUserId(userId).orElseGet(() -> {
            NotificationPreference np = new NotificationPreference();
            np.setUserId(userId);
            return np;
        });
        p.setInAppEnabled(dto.inAppEnabled());
        p.setPushEnabled(dto.pushEnabled());
        p.setEmailEnabled(dto.emailEnabled());
        p.setBookingReminders(dto.bookingReminders());
        p.setSurplusAlerts(dto.surplusAlerts());
        preferenceRepository.save(p);
        return dto;
    }
}
