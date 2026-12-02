package com.elifirem.dto.response;

import org.springframework.core.io.Resource;

// Diskten okunan ilan görseli ve içerik türü (controller bunu HTTP yanıtına çevirir)
public record TicketImageData(Resource resource, String contentType) {}
