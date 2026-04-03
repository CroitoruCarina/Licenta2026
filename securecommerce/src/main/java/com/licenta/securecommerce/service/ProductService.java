package com.licenta.securecommerce.service;

import com.licenta.securecommerce.model.Product;
import com.licenta.securecommerce.repository.ProductRepository;
import com.licenta.securecommerce.repository.ReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ProductService {
    @Autowired
    ProductRepository productRepository;

    @Autowired
    ReviewRepository reviewRepository;

    // Aduce toate produsele din baza de date
    public List<Product> getAllProduct() {
        return productRepository.findAll();
    }

    // Salvează un produs nou sau actualizează unul existent
    public void addProduct(Product product) {
        productRepository.save(product);
    }

    // Șterge un produs după ID
    @Transactional
    public void removeProductById(long id) {
        // 1. Mai întâi ștergem recenziile copil (ca să nu rămână orfane și să dea eroare baza de date)
        reviewRepository.deleteByProductId(id);

        // 2. Apoi ștergem produsul părinte
        productRepository.deleteById(id);
    }

    // Găsește un singur produs (util pentru editare)
    public Optional<Product> getProductById(long id) {
        return productRepository.findById(id);
    }

    // Filtrează produsele după categorie
    public List<Product> getAllProductsByCategoryId(int id) {
        return productRepository.findAllByCategory_Id(id);
    }

    // Modifică getAllStickers să returneze tot ce NU e Tricou sau Cană
    public List<Product> getAllStickers() {
        List<Product> allProducts = productRepository.findAll();
        return allProducts.stream()
                .filter(p -> p.getCategory() != null &&
                        !p.getCategory().getName().equalsIgnoreCase("Tricouri") &&
                        !p.getCategory().getName().equalsIgnoreCase("Căni"))
                .toList();
    }

    // Modifică getAllProductExcludingStickers să arate doar obiectele de bază în shop
    public List<Product> getAllProductExcludingStickers() {
        return productRepository.findAll().stream()
                .filter(p -> p.getCategory() != null &&
                        (p.getCategory().getName().equalsIgnoreCase("Tricouri") ||
                                p.getCategory().getName().equalsIgnoreCase("Căni")))
                .toList();
    }

    // --- METODĂ NOUĂ PENTRU AI ---
    public List<Product> findProductsByTag(String keyword) {
        return productRepository.findByTagsContainingIgnoreCase(keyword);
    }
}