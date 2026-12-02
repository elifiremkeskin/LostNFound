package com.elifirem.entity.enums;

public enum ENotificationType {
    MATCH_LOST,      // Kayıp ilanı sahibine: eşyanız bulundu / eşleşti
    MATCH_FOUND,     // Bulunan eşya ilanı sahibine: eşya eşleşti, teslim edilecek yer
    HANDOVER_LOST,   // Kayıp ilanı sahibine: eşya teslim edildi
    HANDOVER_FOUND   // Bulunan eşya ilanı sahibine: eşya sahibine teslim edildi
}
