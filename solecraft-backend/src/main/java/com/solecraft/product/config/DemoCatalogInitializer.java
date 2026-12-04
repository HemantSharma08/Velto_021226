package com.solecraft.product.config;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.category.entity.Category;
import com.solecraft.category.repository.CategoryRepository;
import com.solecraft.product.entity.Product;
import com.solecraft.product.entity.ProductImage;
import com.solecraft.product.entity.ProductVariant;
import com.solecraft.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@Order(3)
@RequiredArgsConstructor
public class DemoCatalogInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (categoryRepository.count() > 0 || productRepository.count() > 0) {
            return;
        }

        Category running = createCategory("Running Shoes", "Lightweight road and tempo running footwear");
        Category sneakers = createCategory("Lifestyle Sneakers", "Minimalist everyday street silhouettes");
        Category basketball = createCategory("Basketball", "High-support court performance shoes");
        Category court = createCategory("Court Classics", "Heritage leather and canvas low-tops");

        seedProduct(
                "Solecraft AeroStride 1",
                "solecraft-aerostride-1",
                "Breathable daily road trainer with dual-density foam.",
                "Engineered mesh upper with responsive EVA midsole and high-abrasion carbon rubber outsole built for daily miles.",
                new BigDecimal("4499.00"),
                "Solecraft",
                running,
                true,
                "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=900&q=80",
                List.of(
                        variant("SC-AERO-8-RED", "8", "Crimson Red", new BigDecimal("4499.00"), 14),
                        variant("SC-AERO-9-RED", "9", "Crimson Red", new BigDecimal("4499.00"), 18),
                        variant("SC-AERO-10-BLK", "10", "Obsidian Black", new BigDecimal("4699.00"), 4)
                )
        );

        seedProduct(
                "Solecraft Urban Low",
                "solecraft-urban-low",
                "Clean low-top leather sneaker for all-day versatility.",
                "Full-grain tumbled leather upper paired with an ortholite insole and stitched cupsole construction.",
                new BigDecimal("3799.00"),
                "Solecraft",
                sneakers,
                true,
                "https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=900&q=80",
                List.of(
                        variant("SC-URB-8-SND", "8", "Warm Sand", null, 12),
                        variant("SC-URB-9-WHT", "9", "Chalk White", null, 16),
                        variant("SC-URB-10-WHT", "10", "Chalk White", null, 9)
                )
        );

        seedProduct(
                "Solecraft Skyline Hoop",
                "solecraft-skyline-hoop",
                "Explosive court grip and locked-in ankle containment.",
                "Multi-directional herringbone traction outsole with responsive forefoot cushioning for quick cuts.",
                new BigDecimal("5499.00"),
                "Solecraft",
                basketball,
                true,
                "https://images.unsplash.com/photo-1606107557195-0e29a4b5b4aa?auto=format&fit=crop&w=900&q=80",
                List.of(
                        variant("SC-SKY-9-GRN", "9", "Volt Lime", null, 7),
                        variant("SC-SKY-10-GRN", "10", "Volt Lime", null, 3),
                        variant("SC-SKY-11-BLK", "11", "Stealth Black", null, 0)
                )
        );

        seedProduct(
                "Solecraft Court Heritage",
                "solecraft-court-heritage",
                "Timeless court silhouette with suede overlays.",
                "Retro court styling refined with soft suede heel tabs, perforated toe box, and cushioned tongue.",
                new BigDecimal("3299.00"),
                "Solecraft",
                court,
                false,
                "https://images.unsplash.com/photo-1595950653106-6c9ebd614d3a?auto=format&fit=crop&w=900&q=80",
                List.of(
                        variant("SC-CRT-8-PST", "8", "Pastel Cream", null, 15),
                        variant("SC-CRT-9-PST", "9", "Pastel Cream", null, 11)
                )
        );

        log.info("Seeded sample SOLECRAFT categories and footwear products.");
    }

    private Category createCategory(String name, String description) {
        Category cat = new Category();
        cat.setName(name);
        cat.setDescription(description);
        cat.setActive(true);
        return categoryRepository.save(cat);
    }

    private ProductVariant variant(String sku, String size, String color, BigDecimal price, int stock) {
        ProductVariant v = new ProductVariant();
        v.setSku(sku);
        v.setSize(size);
        v.setColor(color);
        v.setPrice(price);
        v.setStockQuantity(stock);
        v.setActive(true);
        return v;
    }

    private void seedProduct(
            String name,
            String slug,
            String shortDesc,
            String desc,
            BigDecimal price,
            String brand,
            Category category,
            boolean featured,
            String imageUrl,
            List<ProductVariant> variants) {

        Product p = new Product();
        p.setName(name);
        p.setSlug(slug);
        p.setShortDescription(shortDesc);
        p.setDescription(desc);
        p.setPrice(price);
        p.setBrand(brand);
        p.setCategory(category);
        p.setStatus("ACTIVE");
        p.setFeatured(featured);

        for (ProductVariant v : variants) {
            p.addVariant(v);
        }

        ProductImage img = new ProductImage();
        img.setImageUrl(imageUrl);
        img.setAltText(name);
        img.setPrimaryImage(true);
        img.setDisplayOrder(1);
        p.addImage(img);

        productRepository.save(p);
    }
}
