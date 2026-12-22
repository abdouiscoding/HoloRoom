package HoloRoom.Factory;

import org.springframework.stereotype.Component;

import HoloRoom.Model.Notification;
import HoloRoom.Model.Products;

// Factory
@Component
public class NotificationFactory {

    public enum NotificationType {
        NEW_PRODUCT,
        BACK_IN_STOCK,
        DAILY_PROMO
    }

    public Notification create(
            NotificationType type,
            Long userId,
            Products product) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setProductId(product.getProductId());
        notification.setType(type.name());

        if (type == NotificationType.NEW_PRODUCT) {
            notification.setTitle("New in store: " + product.getProductName());
            notification.setDescription("A new product is now available in the store.");
        } else if (type == NotificationType.BACK_IN_STOCK) {
            notification.setTitle("Back in store: " + product.getProductName());
            notification.setDescription("An item on your wishlist is available again.");
        } else {
            notification.setTitle("Today's top pick: " + product.getProductName());
            notification.setDescription("Our highest-rated product deserves a spot in your room. Explore it today!");
        }

        notification.setImageUrl(product.getImages() == null || product.getImages().isEmpty()
                ? null
                : product.getImages().get(0).getProductImage());
        return notification;
    }
}
