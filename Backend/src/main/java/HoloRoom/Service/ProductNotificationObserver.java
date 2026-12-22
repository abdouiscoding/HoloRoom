package HoloRoom.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import HoloRoom.Events.ProductCreatedEvent;
import HoloRoom.Events.ProductRestockedEvent;
import HoloRoom.Factory.NotificationFactory;
import HoloRoom.Factory.NotificationFactory.NotificationType;
import HoloRoom.Model.Notification;
import HoloRoom.Model.PWishlistItem;
import HoloRoom.Model.Products;
import HoloRoom.Model.User;
import HoloRoom.Repository.NotificationRepository;
import HoloRoom.Repository.PWishlistItemRepository;
import HoloRoom.Repository.ProductsRepository;
import HoloRoom.Repository.UserRepository;

// Observer
@Component
public class ProductNotificationObserver {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PWishlistItemRepository wishlistItemRepository;

    @Autowired
    private ProductsRepository productsRepository;

    @Autowired
    private NotificationFactory notificationFactory;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onProductCreated(ProductCreatedEvent event) {
        Products product = productsRepository.findById(event.productId()).orElse(null);
        if (product == null) {
            return;
        }
        List<User> customers = userRepository.findByUserRole("USER");
        customers.forEach(user -> notificationRepository.save(
                notificationFactory.create(
                        NotificationType.NEW_PRODUCT,
                        user.getUserId(),
                        product)));
    }

    @EventListener
    @Transactional
    public void onProductRestocked(ProductRestockedEvent event) {
        Products product = productsRepository.findById(event.productId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        Set<Long> interestedUsers = new LinkedHashSet<>();

        for (PWishlistItem item : wishlistItemRepository.findByPId(event.productId())) {
            if (item.getWishlist() != null && item.getWishlist().getUserId() != null) {
                interestedUsers.add(item.getWishlist().getUserId());
            }
        }

        interestedUsers.forEach(userId -> notificationRepository.save(
                notificationFactory.create(
                        NotificationType.BACK_IN_STOCK,
                        userId,
                        product)));
    }
}
