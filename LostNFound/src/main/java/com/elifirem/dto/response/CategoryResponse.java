package com.elifirem.dto.response;
import com.elifirem.entity.Category;

public record CategoryResponse(
        Long id,
        String name
) {
    public static CategoryResponse fromEntity(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName()
        );
    }
}
