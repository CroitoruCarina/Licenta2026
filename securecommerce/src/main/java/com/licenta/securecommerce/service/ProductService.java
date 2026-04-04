package com.licenta.securecommerce.service;

import com.licenta.securecommerce.model.Product;
import com.licenta.securecommerce.repository.ProductRepository;
import com.licenta.securecommerce.repository.ReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Service
public class ProductService {
    @Autowired
    ProductRepository productRepository;

    @Autowired
    ReviewRepository reviewRepository;

    // Aceeași listă universală
    private final List<String> STICKER_CATEGORIES = Arrays.asList(
            "stickere", "animale", "citate", "culori", "flori", "fluturi",
            "frunze", "inimi", "mandala", "modele"
    );

    public List<Product> getAllProduct() {
        return productRepository.findAll();
    }

    public void addProduct(Product product) {
        productRepository.save(product);
    }

    @Transactional
    public void removeProductById(long id) {
        reviewRepository.deleteByProductId(id);
        productRepository.deleteById(id);
    }

    @Transactional
    public void deleteAllStickers() {
        List<Product> stickere = getAllStickers();
        for (Product sticker : stickere) {
            removeProductById(sticker.getId());
        }
    }

    public Optional<Product> getProductById(long id) {
        return productRepository.findById(id);
    }

    public List<Product> getAllProductsByCategoryId(int id) {
        return productRepository.findAllByCategory_Id(id);
    }

    public List<Product> getAllStickers() {
        return productRepository.findAll().stream()
                .filter(p -> p.getCategory() != null && STICKER_CATEGORIES.stream()
                        .anyMatch(stickerCat -> stickerCat.equalsIgnoreCase(p.getCategory().getName().trim())))
                .toList();
    }

    public List<Product> getAllProductExcludingStickers() {
        return productRepository.findAll().stream()
                .filter(p -> p.getCategory() != null && STICKER_CATEGORIES.stream()
                        .noneMatch(stickerCat -> stickerCat.equalsIgnoreCase(p.getCategory().getName().trim())))
                .toList();
    }

    public List<Product> findProductsByTag(String keyword) {
        return productRepository.findByTagsContainingIgnoreCase(keyword);
    }
}