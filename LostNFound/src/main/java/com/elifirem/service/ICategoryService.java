package com.elifirem.service;

import com.elifirem.dto.request.CreateCategoryRequest;
import com.elifirem.dto.response.CategoryResponse;

import java.util.List;

public interface ICategoryService {
    CategoryResponse createCategory(CreateCategoryRequest request);
    List<CategoryResponse> getAllCategories();
    void deleteCategory(Long id);
}
