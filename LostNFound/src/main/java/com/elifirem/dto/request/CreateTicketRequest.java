package com.elifirem.dto.request;
import com.elifirem.entity.enums.ETicketType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateTicketRequest(
        @NotBlank(message = "Başlık zorunludur")
        @Size(max = 150, message = "Başlık en fazla 150 karakter olabilir")
        String title,

        @NotBlank(message = "Eşya betimlemesi/özellikleri zorunludur")
        String description,

        @NotNull(message = "Ticket tipi (LOST veya FOUND) seçilmelidir")
        ETicketType type,

        @NotNull(message = "Olay tarihi zorunludur")
        @PastOrPresent(message = "Kayıp/bulunma tarihi gelecekte bir tarih olamaz")
        LocalDate eventDate,

        @NotBlank(message = "Lokasyon bilgisi zorunludur")
        @Size(max = 255)
        String location,

        @NotNull(message = "Kategori seçilmelidir")
        Long categoryId,

        // Opsiyonel: Kayıp ilanında kullanıcı boş bırakabilir; admin giriyorsa kendi deposu otomatik atanabilir
        Long warehouseId,

        // Opsiyonel: Sadece Admin sisteme üye olmayan dışarıdan birinin kaydını girerken doldurur
        @Size(max = 255)
        String externalContactInfo
) {}
