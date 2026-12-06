package HoloRoom.Service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import HoloRoom.Factory.NotificationFactory;
import HoloRoom.Factory.NotificationFactory.NotificationType;
import HoloRoom.Model.Products;
import HoloRoom.Model.User;
import HoloRoom.Repository.NotificationRepository;
import HoloRoom.Repository.ProductsRepository;
import HoloRoom.Repository.UserRepository;

@Service
public class DailyPromoNotificationService {

    @Autowired
    private ProductsRepository productsRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationFactory notificationFactory;

    @Scheduled(cron = "${notifications.promo.cron:0 0 9 * * *}")
    @Transactional
    public void sendDailyPromo() {
        List<Products> products = productsRepository.findAll();
        if (products.isEmpty()) {
            return;
        }

        Products topRatedProduct = products.stream()
                .filter(product -> product.getProductRating() != null)
                .max(Comparator
                        .comparing(Products::getProductRating)
                        .thenComparing(Products::getPWishes)
                        .thenComparing(
                                Products::getProductAddDate,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(null);

        if (topRatedProduct == null) {
            return;
        }

        LocalDate today = LocalDate.now();
        for (User user : userRepository.findByUserRole("USER")) {
            boolean alreadySent = notificationRepository
                    .findByUserIdOrderByCreatedAtDesc(user.getUserId())
                    .stream()
                    .anyMatch(notification ->
                            NotificationType.DAILY_PROMO.name().equals(notification.getType())
                                    && notification.getProductId() != null
                                    && notification.getProductId().equals(topRatedProduct.getProductId())
                                    && notification.getCreatedAt() != null
                                    && notification.getCreatedAt().toLocalDate().equals(today));

            if (!alreadySent) {
                notificationRepository.save(notificationFactory.create(
                        NotificationType.DAILY_PROMO,
                        user.getUserId(),
                        topRatedProduct));
            }
        }
    }
}
