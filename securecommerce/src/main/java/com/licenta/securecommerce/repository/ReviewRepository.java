package com.licenta.securecommerce.repository;

import com.licenta.securecommerce.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    // Această funcție magică va aduce automat toate recenziile pentru un anumit produs
    List<Review> findByProductId(Long productId);
}