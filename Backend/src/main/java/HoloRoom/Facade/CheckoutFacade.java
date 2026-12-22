package HoloRoom.Facade;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import HoloRoom.Model.Log;
import HoloRoom.Model.OrdersItem;
import HoloRoom.Service.ChargilyService;
import HoloRoom.Service.LogService;
import HoloRoom.Service.OrdersItemService;

// Facade
@Component
public class CheckoutFacade {

    @Autowired
    private ChargilyService chargilyService;

    @Autowired
    private OrdersItemService ordersItemService;

    @Autowired
    private LogService logService;

    @Value("${chargily.webhook.url}")
    private String webhookUrl;

    @Value("${frontend.url}")
    private String frontendUrl;

    public Map<String, String> createPaymentCheckout(
            Long userId,
            Long cartId,
            int couponDiscount,
            double amount,
            String paymentMethod) throws Exception {
        Map<String, String> result = chargilyService.createCheckout(
                userId,
                cartId,
                couponDiscount,
                amount,
                frontendUrl + "/payment/success",
                frontendUrl + "/payment/failure",
                webhookUrl,
                paymentMethod);

        logService.saveLog(new Log(
                "PAYMENT_INITIATED",
                "Chargily checkout created (" + paymentMethod + "), " + amount + " DZD",
                userId));
        return result;
    }

    public boolean verifyWebhookSignature(String payload, String signature) {
        return chargilyService.verifySignature(payload, signature);
    }

    public OrdersItem completePaidCheckout(
            Long userId,
            Long cartId,
            int couponDiscount) {
        OrdersItem saved = ordersItemService.checkoutFromCart(
                userId,
                cartId,
                couponDiscount);

        logService.saveLog(new Log(
                "PAYMENT_SUCCESS",
                "Order paid via Chargily, cart #" + cartId,
                userId));
        return saved;
    }

    public void recordFailedPayment(Long userId) {
        logService.saveLog(new Log(
                "PAYMENT_FAILED",
                "Chargily payment failed",
                userId));
    }

    public OrdersItem checkoutFromCart(
            Long userId,
            Long cartId,
            int couponDiscount) {
        return ordersItemService.checkoutFromCart(
                userId,
                cartId,
                couponDiscount);
    }
}
