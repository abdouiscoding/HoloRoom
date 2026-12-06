package HoloRoom.Controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import HoloRoom.Model.Notification;
import HoloRoom.Repository.UserRepository;
import HoloRoom.Service.DailyPromoNotificationService;
import HoloRoom.Service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DailyPromoNotificationService dailyPromoNotificationService;

    @PostMapping("/promo/send")
    public ResponseEntity<Map<String, String>> sendDailyPromo(Authentication authentication) {
        boolean authorized = authentication != null
                && authentication.getAuthorities().stream()
                        .anyMatch(authority ->
                                "ROLE_ADMIN".equals(authority.getAuthority())
                                        || "ROLE_MARKETING_MANAGER".equals(authority.getAuthority())
                                        || "ADMIN".equals(authority.getAuthority())
                                        || "MARKETING_MANAGER".equals(authority.getAuthority()));

        if (!authorized) {
            return ResponseEntity.status(403).build();
        }

        dailyPromoNotificationService.sendDailyPromo();
        return ResponseEntity.ok(Map.of("message", "Daily promo notification sent"));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Notification>> getByUserId(
            @PathVariable Long userId, Authentication authentication) {
        if (!isRequestingUser(userId, authentication)) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(notificationService.getByUserId(userId));
    }

    @PatchMapping("/user/{userId}/{notificationId}/state")
    public ResponseEntity<?> updateState(
            @PathVariable Long userId,
            @PathVariable Long notificationId,
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        if (!isRequestingUser(userId, authentication)) {
            return ResponseEntity.status(403).build();
        }
        try {
            return notificationService.updateState(userId, notificationId, body.get("state"))
                    .<ResponseEntity<?>>map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.notFound().build());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    private boolean isRequestingUser(Long userId, Authentication authentication) {
        return authentication != null
                && userRepository.findByUserName(authentication.getName())
                        .map(user -> userId.equals(user.getUserId()))
                        .orElse(false);
    }
}
