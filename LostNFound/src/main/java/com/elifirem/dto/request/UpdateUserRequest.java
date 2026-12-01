package com.elifirem.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @NotBlank(message = "Kullanıcı adı zorunludur")
        @Size(max = 50, message = "Kullanıcı adı en fazla 50 karakter olabilir")
        String username,

        @NotBlank(message = "Ad soyad zorunludur")
        @Size(max = 50, message = "Ad soyad en fazla 50 karakter olabilir")
        String fullName,

        // Opsiyonel: null veya boş bırakılırsa mevcut şifre korunur
        @Size(min = 4, message = "Şifre en az 4 karakter olmalıdır")
        String password,

        // Sadece hedef kullanıcı ADMIN ise kullanılır
        Long warehouseId
) {}
