package com.elifirem.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateWarehouseRequest(
        @NotBlank(message = "Depo adı boş bırakılamaz")
        @Size(max = 100, message = "Depo adı en fazla 100 karakter olabilir")
        String name,

        @NotBlank(message = "Depo lokasyonu boş bırakılamaz")
        @Size(max = 255, message = "Lokasyon en fazla 255 karakter olabilir")
        String location,

        // Opsiyonel: null ise depoya atanmış yönetici değişmez
        Long adminId
) {}
