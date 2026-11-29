package HoloRoom.Service;

import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import HoloRoom.Events.ProductRestockedEvent;
import HoloRoom.Model.PSizeColorStock;
import HoloRoom.Repository.PSizeColorStockRepository;

@Service
public class PSizeColorStockService {
    @Autowired
    private PSizeColorStockRepository pSizeColorStockRepository;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    // Retrieve all size/color/stock entries for a product
    public List<PSizeColorStock> getProductSizeColorStocks(Long productId) {
        return pSizeColorStockRepository.findByProduct_PId(productId);
    }

    // Retrieve specific size/color/stock entry by ID
    public Optional<PSizeColorStock> getSizeColorStockById(Long id) {
        return pSizeColorStockRepository.findById(id);
    }

    // Save or update size/color/stock entry
    @Transactional
    public PSizeColorStock saveSizeColorStock(PSizeColorStock pscs) {
        PSizeColorStock existing = pscs.getPscsId() == null
                ? null
                : pSizeColorStockRepository.findById(pscs.getPscsId()).orElse(null);
        if (existing != null && pscs.getProduct() == null) {
            pscs.setProduct(existing.getProduct());
        }

        Long productId = pscs.getProduct() == null
                ? null
                : pscs.getProduct().getProductId();
        int previousTotalStock = productId == null ? 0 : getTotalStock(productId);
        PSizeColorStock saved = pSizeColorStockRepository.save(pscs);
        if (productId != null && previousTotalStock <= 0 && getTotalStock(productId) > 0) {
            eventPublisher.publishEvent(new ProductRestockedEvent(productId));
        }
        return saved;
    }

    // Delete size/color/stock entry by ID
    public void deleteSizeColorStock(Long id) {
        pSizeColorStockRepository.deleteById(id);
    }

    // Update stock quantity for a specific size/color entry
    @Transactional
    public void updateStock(Long id, int newStock) {
        PSizeColorStock pscs = pSizeColorStockRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Size/Color entry not found"));
        Long productId = pscs.getProduct().getProductId();
        int previousTotalStock = getTotalStock(productId);
        pscs.setProductStock(newStock);
        pSizeColorStockRepository.save(pscs);
        if (previousTotalStock <= 0 && getTotalStock(productId) > 0) {
            eventPublisher.publishEvent(new ProductRestockedEvent(productId));
        }
    }

    private int getTotalStock(Long productId) {
        return pSizeColorStockRepository.findByProduct_PId(productId).stream()
                .mapToInt(PSizeColorStock::getProductStock)
                .sum();
    }
}