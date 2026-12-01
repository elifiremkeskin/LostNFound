package com.elifirem.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Kullanıcı kendi profilinde yalnızca ad soyad ve şifreyi değiştirebilir.
// Kullanıcı adı, rol ve depo bilgisi bu istekle değiştirilemez.
public record UpdateProfileRequest(
        @NotBlank(message = "Ad soyad zorunludur")
        @Size(max = 100, message = "Ad soyad en fazla 100 karakter olabilir")
        String fullName,

        // Şifre değiştirilecekse zorunlu
        String currentPassword,

        // Opsiyonel: boş bırakılırsa şifre değişmez
        @Size(min = 4, message = "Yeni şifre en az 4 karakter olmalıdır")
        String newPassword
) {}
