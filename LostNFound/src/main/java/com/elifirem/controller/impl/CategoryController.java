package com.elifirem.controller.impl;

import com.elifirem.controller.ICategoryController;
import com.elifirem.dto.request.CreateCategoryRequest;
import com.elifirem.dto.response.CategoryResponse;
import com.elifirem.entity.User;
import com.elifirem.entity.enums.ERole;
import com.elifirem.exception.BusinessException;
import com.elifirem.service.ICategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController implements ICategoryController {

    private final ICategoryService categoryService;

    @PostMapping
    @Override
    public ResponseEntity<CategoryResponse> createCategory(
            @Valid @RequestBody CreateCategoryRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        if (currentUser.getRole() != ERole.SUPER_ADMIN) {
            throw new BusinessException("Kategori ekleme yetkisi yalnızca SUPER_ADMIN rolüne aittir.");
        }
        return new ResponseEntity<>(categoryService.createCategory(request), HttpStatus.CREATED);
    }

    @GetMapping
    @Override
    public ResponseEntity<List<CategoryResponse>> getAllCategories() {
        return ResponseEntity.ok(categoryService.getAllCategories());
    }

    @DeleteMapping("/{id}")
    @Override
    public ResponseEntity<Void> deleteCategory(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ) {
        if (currentUser.getRole() != ERole.SUPER_ADMIN) {
            throw new BusinessException("Kategori silme yetkisi yalnızca SUPER_ADMIN rolüne aittir.");
        }
        categoryService.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }
}
