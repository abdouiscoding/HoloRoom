package HoloRoom.Controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import HoloRoom.Model.PCategories;
import HoloRoom.Model.PImages;
import HoloRoom.Model.PSizeColorStock;
import HoloRoom.Model.Products;
import HoloRoom.Events.ProductCreatedEvent;
import HoloRoom.Events.ProductRestockedEvent;
import HoloRoom.Repository.PCategoriesRepository;
import HoloRoom.Repository.PImagesRepository;
import HoloRoom.Repository.PSizeColorStockRepository;
import HoloRoom.Service.FeaturedProductsService;
import HoloRoom.Service.PCartItemService;
import HoloRoom.Service.PReviewsService;
import HoloRoom.Service.PWishlistService;
import HoloRoom.Service.ProductsService;
import HoloRoom.Service.SupabaseStorageService;

@RestController
@RequestMapping("/api/products")
public class ProductsController {

    @Autowired
    private ProductsService productsService;

    @Autowired
    private PImagesRepository imagesRepository;

    @Autowired
    private PSizeColorStockRepository sizeColorRepository;

    @Autowired
    private PCategoriesRepository categoriesRepository;

    @Autowired 
    private PCartItemService cartItemService;

    @Autowired 
    private PWishlistService wishlistService;

    @Autowired
    private PReviewsService reviewsService;

    @Autowired
    private FeaturedProductsService featuredService;

    @Autowired
    private SupabaseStorageService supabaseStorageService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    //upload
    @PostMapping("/upload-model/{id}")
    public ResponseEntity<?> uploadModel(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {

        try {
            Products p = productsService.uploadModel(id, file);
            return ResponseEntity.ok(p);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/update-placement/{id}")
    public ResponseEntity<?> updatePlacement(
            @PathVariable Long id,
            @RequestParam("placement") String placement) {

        try {
            Products p = productsService.updatePlacement(id, placement);
            return ResponseEntity.ok(p);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/update-size/{id}")
    public ResponseEntity<?> updateSize(
            @PathVariable Long id,
            @RequestParam("width") float width,
            @RequestParam("height") float height) {

        try {
            Products p = productsService.updateSize(id, width, height);
            return ResponseEntity.ok(p);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/upload-image/{id}")
    public ResponseEntity<?> uploadImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        try {
            Products p = productsService.uploadImage(id, file);
            return ResponseEntity.ok(p);
        }
        catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", e.getMessage()));
        }
        catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", e.getMessage()));
        }
    }   

    // GET all products
    @GetMapping("/get")
    public ResponseEntity<List<Products>> getAllProducts() {
        List<Products> products = productsService.getAllProducts();
        return new ResponseEntity<>(products, HttpStatus.OK);
    }

    // GET product by ID
    @GetMapping("/get/{id}")
    public ResponseEntity<Products> getProductById(@PathVariable Long id) {
        Products product = productsService.getProductById(id);
        return product != null
                ? new ResponseEntity<>(product, HttpStatus.OK)
                : new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }

    @PostMapping("/create")
    public ResponseEntity<Products> createProduct(@RequestBody Products product) {
    
    // 1. Link OneToMany (Images)
    if (product.getImages() != null) {
        for (PImages img : product.getImages()) {
            img.setProduct(product);
        }
    }

    // 2. Link OneToMany (SizeColors)
    if (product.getSizeColorStock() != null) {
        for (PSizeColorStock scs : product.getSizeColorStock()) {
            scs.setProduct(product);
        }
    }

    // 3. Handle ManyToMany (Categories)
    if (product.getCategories() != null) {
        List<PCategories> persistedCategories = new ArrayList<>();
        for (PCategories cat : product.getCategories()) {
            // Find existing category by name so we don't duplicate "Hoodie"
            PCategories existing = categoriesRepository
                    .findBypCategory(cat.getProductCategory()) 
                    .orElseGet(() -> categoriesRepository.save(cat));
            persistedCategories.add(existing);
        }
        product.setCategories(persistedCategories);
    }

    Products savedProduct = productsService.saveProduct(product);
    eventPublisher.publishEvent(new ProductCreatedEvent(savedProduct.getProductId()));
    return new ResponseEntity<>(savedProduct, HttpStatus.CREATED);
}

    // DELETE product
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        Products product = productsService.getProductById(id);
        if (product != null) {
            featuredService.deleteByProduct(id);
            cartItemService.delete(id);
            wishlistService.removebypId(id);
            reviewsService.removebyId(id);
            imagesRepository.deleteAll(product.getImages());
            sizeColorRepository.deleteAll(product.getSizeColorStock());
            productsService.deleteProduct(id);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        }
        return new ResponseEntity<>(HttpStatus.NOT_FOUND);
    }


    //updates

    @PutMapping("/update-full/{id}")
    public ResponseEntity<Products> updateFull(
            @PathVariable Long id,
            @RequestBody Products body) {

        Products p = productsService.getProductById(id);

        if (p == null) {
            return ResponseEntity.notFound().build();
        }

        // =========================
        // BASIC
        // =========================
        p.setProductName(body.getProductName());
        p.setProductPrice(body.getProductPrice());
        p.setProductBrand(body.getProductBrand());
        p.setProductDescription(body.getProductDescription());
        p.setProductPlacement(body.getProductPlacement());
        p.setPWidth(body.getPWidth());
        p.setPHeight(body.getPHeight());

        // =========================
        // CATEGORIES
        // =========================
        if (body.getCategories() != null) {

            List<PCategories> cats = new ArrayList<>();

            for (PCategories c : body.getCategories()) {

                PCategories existing = categoriesRepository
                    .findBypCategory(c.getProductCategory())
                    .orElseGet(() -> categoriesRepository.save(c));

                cats.add(existing);
            }

            p.setCategories(cats);
        }

        // =========================
        // PSCS
        // =========================
        boolean wasOutOfStock = p.getSizeColorStock().stream()
                .mapToInt(PSizeColorStock::getProductStock)
                .sum() <= 0;

        if (body.getSizeColorStock() != null) {

            p.getSizeColorStock().clear();

            for (PSizeColorStock scs : body.getSizeColorStock()) {

                scs.setProduct(p);

                p.getSizeColorStock().add(scs);
            }
        }

        // =========================
        // IMAGES SYNC
        // =========================
        if (body.getImages() != null) {

            List<PImages> keptImages = new ArrayList<>();

            for (PImages incoming : body.getImages()) {

                // existing image
                if (incoming.getProductImage() != null) {

                    Optional<PImages> existingImage =
                        p.getImages()
                        .stream()
                        .filter(img ->
                            img.getProductImage()
                            .equals(incoming.getProductImage())
                        )
                        .findFirst();

                    existingImage.ifPresent(keptImages::add);
                }
            }

            // detect deleted images
            List<PImages> toDelete = new ArrayList<>();

            for (PImages existing : p.getImages()) {

                boolean stillExists = keptImages.stream()
                    .anyMatch(k ->
                        k.getProductImage()
                        .equals(existing.getProductImage())
                    );

                if (!stillExists) {
                    toDelete.add(existing);
                }
            }

            // delete removed images from supabase
            for (PImages img : toDelete) {

                if (img.getProductImage() != null) {

                    
                    supabaseStorageService.deleteFile(img.getProductImage());
                }
            }

            // replace images list
            p.getImages().clear();

            for (PImages img : keptImages) {

                img.setProduct(p);

                p.getImages().add(img);
            }
        }

        boolean isInStock = p.getSizeColorStock().stream()
                .mapToInt(PSizeColorStock::getProductStock)
                .sum() > 0;
        Products savedProduct = productsService.saveProduct(p);
        if (wasOutOfStock && isInStock) {
            eventPublisher.publishEvent(new ProductRestockedEvent(savedProduct.getProductId()));
        }
        return ResponseEntity.ok(savedProduct);
    }

    @PatchMapping("/update-basic/{id}")
    public ResponseEntity<Products> updateBasic(
            @PathVariable Long id,
            @RequestBody Products body) {

        Products p = productsService.getProductById(id);
        if (p == null) return ResponseEntity.notFound().build();

        p.setProductName(body.getProductName());
        p.setProductPrice(body.getProductPrice());
        p.setProductBrand(body.getProductBrand());
        p.setProductDescription(body.getProductDescription());

        return ResponseEntity.ok(productsService.saveProduct(p));
    }


    @PatchMapping("/ar/{id}")
    public ResponseEntity<?> updateAR(
            @PathVariable Long id,
            @RequestBody Products body) {

        Products p = productsService.getProductById(id);
        if (p == null) return ResponseEntity.notFound().build();

        p.setProductARSupport(body.isProductARSupport());

        return ResponseEntity.ok(productsService.saveProduct(p));
    }

    
}