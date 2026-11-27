package com.elifirem.controller;

import com.elifirem.dto.request.CreateCategoryRequest;
import com.elifirem.dto.response.CategoryResponse;
import com.elifirem.entity.User;
import org.springframework.http.ResponseEntity;

import java.util.List;

public interface ICategoryController {
    ResponseEntity<CategoryResponse> createCategory(CreateCategoryRequest request, User currentUser);
    ResponseEntity<List<CategoryResponse>> getAllCategories();
    ResponseEntity<Void> deleteCategory(Long id, User currentUser);
}
