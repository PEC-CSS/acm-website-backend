package com.pecacm.backend.response;

import com.pecacm.backend.entities.Subgroup;

public record SubgroupResponse(Integer id, String name, String description, String logoUrl) {
    public static SubgroupResponse from(Subgroup subgroup) {
        return new SubgroupResponse(subgroup.getId(), subgroup.getName(), subgroup.getDescription(), subgroup.getLogoUrl());
    }
}
