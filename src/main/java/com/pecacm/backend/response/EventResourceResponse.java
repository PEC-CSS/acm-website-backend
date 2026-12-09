package com.pecacm.backend.response;

import com.pecacm.backend.entities.EventResource;
import com.pecacm.backend.enums.ResourceType;

public record EventResourceResponse(Integer id, String title, String url, ResourceType type) {
    public static EventResourceResponse from(EventResource resource) {
        return new EventResourceResponse(resource.getId(), resource.getTitle(), resource.getUrl(), resource.getType());
    }
}
