package com.licenta.securecommerce.repository;

import com.licenta.securecommerce.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Integer> {
    // Aici nu trebuie să scriem nimic! Spring Boot știe deja cum să salveze, să șteargă și să caute categorii.
}
