package com.pecacm.backend.model;

import java.util.List;

public record ProjectRequest(
        String title,
        String description,
        List<String> techStack,
        String repoUrl,
        String demoUrl,
        Boolean openToCollaboration
) {
}
