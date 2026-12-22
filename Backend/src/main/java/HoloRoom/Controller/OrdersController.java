package HoloRoom.Controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import HoloRoom.Model.Orders;
import HoloRoom.Model.OrdersItem;
import HoloRoom.Facade.CheckoutFacade;
import HoloRoom.Service.OrdersItemService;
import HoloRoom.Service.OrdersService;

@RestController
@RequestMapping("/api/orders")
public class OrdersController {

    @Autowired
    private OrdersService ordersService;

    @Autowired
    private OrdersItemService ordersItemService;

    @Autowired
    private CheckoutFacade checkoutFacade;

    @GetMapping("/get")
    public ResponseEntity<List<Orders>> getAllOrders() {
        List<Orders> orders = ordersService.getAllOrders();
        return new ResponseEntity<>(orders, HttpStatus.OK);
    }

    @GetMapping("/getall")
    public ResponseEntity<List<Orders>> getOrders() {
        return ResponseEntity.ok(ordersService.getAllOrders());
    }

    @GetMapping("/get/{ordersId}")
    public ResponseEntity<OrdersItem> getOrderById(@PathVariable Long ordersId) {
        OrdersItem order = ordersItemService.getOrderItemById(ordersId);
        return order != null
                ? new ResponseEntity<>(order, HttpStatus.OK)
                : new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<OrdersItem>> getOrderItemsByUserId(@PathVariable Long userId) {
        List<OrdersItem> orderItems = ordersItemService.getOrderItemsByUserId(userId);
        return new ResponseEntity<>(orderItems, HttpStatus.OK);
    }

    @GetMapping("/userhas/{userId}")
    public ResponseEntity<Boolean> userHasOrders(@PathVariable Long userId) {
        boolean hasOrders = ordersService.userHasOrders(userId);
        return new ResponseEntity<>(hasOrders, HttpStatus.OK);
    }

    @PostMapping("/create/{userId}")
    public ResponseEntity<OrdersItem> createOrderItem(@PathVariable Long userId, @RequestBody OrdersItem orderItem) {
        try {
            OrdersItem savedOrderItem = ordersItemService.saveOrderItem(orderItem);
            ordersService.addorderitemtolist(userId,savedOrderItem);
            return new ResponseEntity<>(savedOrderItem, HttpStatus.CREATED);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        }
    }

    @PutMapping("/update/status/{orderItemId}")
    public ResponseEntity<OrdersItem> updateOrderItemStatus(@PathVariable Long orderItemId, @RequestBody UpdateStatusRequest request) {
        try {
            OrdersItem updatedOrderItem = ordersItemService.updateOrderItemStatus(orderItemId, request.getStatus());
            return updatedOrderItem != null
                    ? new ResponseEntity<>(updatedOrderItem, HttpStatus.OK)
                    : new ResponseEntity<>(HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        }
    }

    @DeleteMapping("/delete/{orderItemId}")
    public ResponseEntity<Void> deleteOrderItem(@PathVariable Long orderItemId) {
        try {
            ordersItemService.deleteOrderItem(orderItemId);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        }
    }

    @GetMapping("/{orderId}/items")
    public ResponseEntity<List<OrdersItem>> getOrderItems(@PathVariable Long orderId) {
        List<OrdersItem> items = ordersService.getAllOrderItems(orderId);
        return new ResponseEntity<>(items, HttpStatus.OK);
    }

    @PutMapping("/cancel/{orderItemId}")
    public ResponseEntity<OrdersItem> cancelOrderItem(@PathVariable Long orderItemId) {
        try {
            OrdersItem canceled = ordersItemService.cancelOrderItem(orderItemId);
            return canceled != null
                    ? new ResponseEntity<>(canceled, HttpStatus.OK)
                    : new ResponseEntity<>(HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new ResponseEntity<>(HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/checkout/{userId}")
    public ResponseEntity<OrdersItem> checkoutFromCart(
            @PathVariable Long userId,
            @RequestBody CheckoutRequest request) {
        try {
            OrdersItem saved = checkoutFacade.checkoutFromCart(
                userId,
                request.getCartId(),
                request.getCouponDiscount() == null ? 0 : request.getCouponDiscount()
            );
            return saved != null
                    ? new ResponseEntity<>(saved, HttpStatus.CREATED)
                    : new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        }
    }

    public static class CheckoutRequest {
        private Long cartId;
        private String paymentMethod;
        private Integer couponDiscount;

        public Long getCartId() { return cartId; }
        public void setCartId(Long cartId) { this.cartId = cartId; }
        public String getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
        public Integer getCouponDiscount() { return couponDiscount; }
        public void setCouponDiscount(Integer couponDiscount) { this.couponDiscount = couponDiscount; }
    }

    public static class UpdateStatusRequest {
        private String status;

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }
}
