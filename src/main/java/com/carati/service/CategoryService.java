package com.carati.service;

import com.carati.model.Category;
import com.carati.repository.CategoryRepository;
import com.carati.repository.PieceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Staff: categories. Names are unique whatever their case ("Rings" and "rings" cannot both exist). */
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final PieceRepository pieceRepository;

    public CategoryService(CategoryRepository categoryRepository, PieceRepository pieceRepository) {
        this.categoryRepository = categoryRepository;
        this.pieceRepository = pieceRepository;
    }

    @Transactional(readOnly = true)
    public List<Category> list() {
        return categoryRepository.findAllByOrderByNameAsc();
    }

    /** Each category with how many pieces use it. */
    @Transactional(readOnly = true)
    public Map<Category, Long> listWithCounts() {
        Map<Category, Long> result = new LinkedHashMap<>();
        for (Category c : list()) result.put(c, pieceRepository.countByCategory(c));
        return result;
    }

    @Transactional
    public Category create(String name) {
        String clean = name.trim();
        if (categoryRepository.findByNameIgnoreCase(clean).isPresent()) {
            throw new ShopException("name", "A category called \"" + clean + "\" already exists");
        }
        return categoryRepository.save(new Category(clean));
    }

    @Transactional
    public void rename(Long id, String name) {
        String clean = name.trim();
        Category category = categoryRepository.findById(id).orElseThrow(() -> new ShopException("Category not found"));
        categoryRepository.findByNameIgnoreCase(clean)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new ShopException("A category called \"" + clean + "\" already exists");
                });
        category.setName(clean);
    }

    @Transactional
    public void delete(Long id) {
        Category category = categoryRepository.findById(id).orElseThrow(() -> new ShopException("Category not found"));
        long used = pieceRepository.countByCategory(category);
        if (used > 0) {
            throw new ShopException("\"" + category.getName() + "\" is used by " + used + " piece(s); move them first");
        }
        categoryRepository.delete(category);
    }
}
