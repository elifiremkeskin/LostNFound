package com.elifirem.service.impl;

import com.elifirem.service.ICategoryService;
import com.elifirem.dto.request.CreateCategoryRequest;
import com.elifirem.dto.response.CategoryResponse;
import com.elifirem.entity.Category;
import com.elifirem.exception.BusinessException;
import com.elifirem.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService implements ICategoryService {

    private final CategoryRepository categoryRepository;

    @Override
    @Transactional
    public CategoryResponse createCategory(CreateCategoryRequest request) {
        if (categoryRepository.existsByNameIgnoreCaseAndIsDeletedFalse(request.name())) {
            throw new BusinessException("Bu kategori zaten mevcut: " + request.name());
        }

        Category category = Category.builder()
                .name(request.name())
                .build();

        return CategoryResponse.fromEntity(categoryRepository.save(category));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategories() {
        return categoryRepository.findAllByIsDeletedFalse().stream()
                .map(CategoryResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new BusinessException("Kategori bulunamadı: " + id));
        category.setDeleted(true);
        categoryRepository.save(category);
    }
}
