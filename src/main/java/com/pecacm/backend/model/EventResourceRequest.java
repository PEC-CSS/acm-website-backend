package com.pecacm.backend.model;

import com.pecacm.backend.enums.ResourceType;

public record EventResourceRequest(String title, String url, ResourceType type) {
}
