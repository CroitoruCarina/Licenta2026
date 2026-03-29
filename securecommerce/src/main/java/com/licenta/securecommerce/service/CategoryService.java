package com.licenta.securecommerce.service;

import com.licenta.securecommerce.model.Category;
import com.licenta.securecommerce.repository.CategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class CategoryService {

    @Autowired
    CategoryRepository categoryRepository;

    // Metodă care aduce toate categoriile din baza de date
    public List<Category> getAllCategory() {
        return categoryRepository.findAll();
    }

    // Afișează DOAR produsele de bază în meniul lateral
    public List<Category> getAllCategoryExcludingStickers() {
        List<Category> allCategories = categoryRepository.findAll();
        return allCategories.stream()
                .filter(c -> c.getName().equalsIgnoreCase("Tricouri") ||
                        c.getName().equalsIgnoreCase("Căni"))
                .toList();
    }

    // Metodă care adaugă o categorie nouă
    public void addCategory(Category category) {
        categoryRepository.save(category);
    }
}
