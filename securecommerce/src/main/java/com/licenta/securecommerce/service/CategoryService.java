package com.licenta.securecommerce.service;

import com.licenta.securecommerce.model.Category;
import com.licenta.securecommerce.repository.CategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
public class CategoryService {

    @Autowired
    CategoryRepository categoryRepository;

    // Folosim o listă cu litere mici pentru o comparație universală și invincibilă
    private final List<String> STICKER_CATEGORIES = Arrays.asList(
            "stickere", "animale", "citate", "culori", "flori", "fluturi",
            "frunze", "inimi", "mandala", "modele"
    );

    public List<Category> getAllCategory() {
        return categoryRepository.findAll();
    }

    // Filtrul suprem: ignoră majusculele și taie spațiile (trim)
    public List<Category> getAllCategoryExcludingStickers() {
        return categoryRepository.findAll().stream()
                .filter(c -> c.getName() != null && STICKER_CATEGORIES.stream()
                        .noneMatch(stickerCat -> stickerCat.equalsIgnoreCase(c.getName().trim())))
                .toList();
    }

    public void addCategory(Category category) {
        categoryRepository.save(category);
    }
}