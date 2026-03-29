package com.licenta.securecommerce.repository;

import com.licenta.securecommerce.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    // Această metodă ne va ajuta mai târziu să filtrăm produsele pe categorii
    List<Product> findAllByCategory_Id(int id);

    // --- METODĂ NOUĂ PENTRU AI ---
    // Caută automat în baza de date produsele (stickerele) care conțin un anumit cuvânt la secțiunea "tags"
    List<Product> findByTagsContainingIgnoreCase(String keyword);
}