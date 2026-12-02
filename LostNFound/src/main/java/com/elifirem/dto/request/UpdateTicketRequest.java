package com.elifirem.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// İlan sahibinin düzenleyebildiği alanlar. Tür (LOST/FOUND), depo ve durum bu istekle değiştirilemez.
public record UpdateTicketRequest(
        @NotBlank(message = "Başlık zorunludur")
        @Size(max = 150, message = "Başlık en fazla 150 karakter olabilir")
        String title,

        @NotBlank(message = "Eşya betimlemesi/özellikleri zorunludur")
        String description,

        @NotNull(message = "Olay tarihi zorunludur")
        @PastOrPresent(message = "Kayıp/bulunma tarihi gelecekte bir tarih olamaz")
        LocalDate eventDate,

        @NotBlank(message = "Lokasyon bilgisi zorunludur")
        @Size(max = 255)
        String location,

        @NotNull(message = "Kategori seçilmelidir")
        Long categoryId,

        // Yalnızca ADMIN / SUPER_ADMIN doldurabilir (oluşturmadaki kuralla aynı)
        @Size(max = 255)
        String externalContactInfo
) {}
