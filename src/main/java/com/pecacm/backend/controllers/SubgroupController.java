package com.pecacm.backend.controllers;

import com.pecacm.backend.constants.Constants;
import com.pecacm.backend.model.SubgroupRequest;
import com.pecacm.backend.response.SubgroupResponse;
import com.pecacm.backend.services.SubgroupService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/subgroups")
public class SubgroupController {

    private final SubgroupService subgroupService;

    public SubgroupController(SubgroupService subgroupService) {
        this.subgroupService = subgroupService;
    }

    @GetMapping
    @PreAuthorize(Constants.HAS_ROLE_MEMBER_AND_ABOVE)
    public ResponseEntity<List<SubgroupResponse>> getSubgroups() {
        return ResponseEntity.ok(subgroupService.getAll());
    }

    @PostMapping
    @PreAuthorize(Constants.HAS_ROLE_CORE_AND_ABOVE)
    public ResponseEntity<SubgroupResponse> createSubgroup(@RequestBody SubgroupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(subgroupService.create(request));
    }
}
