package HoloRoom.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import HoloRoom.Model.Notification;
import HoloRoom.Repository.NotificationRepository;

@Service
public class NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    public List<Notification> getByUserId(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public Optional<Notification> updateState(Long userId, Long notificationId, String state) {
        if (!"READ".equalsIgnoreCase(state) && !"UNREAD".equalsIgnoreCase(state)) {
            throw new IllegalArgumentException("State must be READ or UNREAD");
        }

        return notificationRepository.findById(notificationId)
                .filter(notification -> userId.equals(notification.getUserId()))
                .map(notification -> {
                    notification.setState(state.toUpperCase(Locale.ROOT));
                    return notificationRepository.save(notification);
                });
    }
}
