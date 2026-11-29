package HoloRoom.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import HoloRoom.Events.ProductCreatedEvent;
import HoloRoom.Events.ProductRestockedEvent;
import HoloRoom.Model.Notification;
import HoloRoom.Model.PWishlistItem;
import HoloRoom.Model.Products;
import HoloRoom.Model.User;
import HoloRoom.Repository.NotificationRepository;
import HoloRoom.Repository.PWishlistItemRepository;
import HoloRoom.Repository.ProductsRepository;
import HoloRoom.Repository.UserRepository;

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

    @EventListener
    @Transactional
    public void onProductCreated(ProductCreatedEvent event) {
        Products product = productsRepository.findById(event.productId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        List<User> customers = userRepository.findByUserRole("USER");
        String title = "New in store: " + product.getProductName();
        String description = "A new product is now available in the store.";

        customers.forEach(user -> notificationRepository.save(
                createNotification(user.getUserId(), product, "NEW_PRODUCT", title, description)));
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

        String title = "Back in store: " + product.getProductName();
        String description = "An item on your wishlist is available again.";
        interestedUsers.forEach(userId -> notificationRepository.save(
                createNotification(userId, product, "BACK_IN_STOCK", title, description)));
    }

    private Notification createNotification(
            Long userId, Products product, String type, String title, String description) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setProductId(product.getProductId());
        notification.setType(type);
        notification.setTitle(title);
        notification.setDescription(description);
        notification.setImageUrl(product.getImages() == null || product.getImages().isEmpty()
                ? null
                : product.getImages().get(0).getProductImage());
        return notification;
    }
}
