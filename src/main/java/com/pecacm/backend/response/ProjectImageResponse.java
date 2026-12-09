package com.pecacm.backend.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.pecacm.backend.entities.ProjectImage;

public record ProjectImageResponse(Integer id, String imageUrl, @JsonProperty("isCover") boolean isCover, int displayOrder) {
    public static ProjectImageResponse from(ProjectImage image) {
        return new ProjectImageResponse(image.getId(), image.getImageUrl(), image.isCover(), image.getDisplayOrder());
    }
}
