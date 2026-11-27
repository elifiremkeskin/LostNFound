package com.elifirem.dto.request;

import com.elifirem.entity.enums.ERole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank(message = "Kullanıcı adı zorunludur")
        @Size(max = 50, message = "Kullanıcı adı en fazla 50 karakter olabilir")
        String username,

        @NotBlank(message = "Ad soyad zorunludur")
        @Size(max = 50, message = "Ad soyad en fazla 50 karakter olabilir")
        String fullName,

        @NotBlank(message = "Şifre zorunludur")
        @Size(min = 4, message = "Şifre en az 4 karakter olmalıdır")
        String password,

        @NotNull(message = "Kullanıcı rolü seçilmelidir")
        ERole role,

        // Sadece role = ADMIN ise doldurulur, USER veya SUPER_ADMIN için null gönderilir
        Long warehouseId
) {}