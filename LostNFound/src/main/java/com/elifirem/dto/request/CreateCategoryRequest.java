package com.elifirem.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(
        @NotBlank(message = "Kategori adı boş bırakılamaz")
        @Size(max = 50, message = "Kategori adı en fazla 50 karakter olabilir")
        String name
) {}
