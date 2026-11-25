package com.elifirem.entity.enums;

public enum ETicketStatus {
    OPEN,       // Aktif ilan
    MATCHED,    // Potansiyel eşleşme sağlandı
    RESOLVED,   // Eşya sahibine teslim edildi / Bulundu
    CLOSED      // İptal edildi veya zaman aşımına uğradı
}
