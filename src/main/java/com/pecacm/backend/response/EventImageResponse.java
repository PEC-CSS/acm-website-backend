package com.pecacm.backend.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.pecacm.backend.entities.EventImage;

public record EventImageResponse(Integer id, String imageUrl, @JsonProperty("isCover") boolean isCover, int displayOrder) {
    public static EventImageResponse from(EventImage image) {
        return new EventImageResponse(image.getId(), image.getImageUrl(), image.isCover(), image.getDisplayOrder());
    }
}
