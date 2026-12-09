package com.pecacm.backend.services;

import com.pecacm.backend.entities.Subgroup;
import com.pecacm.backend.exception.AcmException;
import com.pecacm.backend.model.SubgroupRequest;
import com.pecacm.backend.repository.SubgroupRepository;
import com.pecacm.backend.response.SubgroupResponse;
import com.pecacm.backend.util.RequestUtils;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SubgroupService implements ApplicationRunner {

    static final List<String> DEFAULT_SUBGROUPS = List.of("ML", "DEV", "CYBER", "CP", "ACM SOCIALS", "WIT");

    private final SubgroupRepository subgroupRepository;

    public SubgroupService(SubgroupRepository subgroupRepository) {
        this.subgroupRepository = subgroupRepository;
    }

    /* Seeds only an empty table, so later changes made at runtime are never overwritten */
    @Override
    public void run(ApplicationArguments args) {
        if (subgroupRepository.count() == 0) {
            subgroupRepository.saveAll(DEFAULT_SUBGROUPS.stream()
                    .map(name -> Subgroup.builder().name(name).build())
                    .toList());
        }
    }

    public List<SubgroupResponse> getAll() {
        return subgroupRepository.findAll(Sort.by("id")).stream().map(SubgroupResponse::from).toList();
    }

    public SubgroupResponse create(SubgroupRequest request) {
        String name = RequestUtils.requireText(request.name(), "name");
        if (subgroupRepository.existsByNameIgnoreCase(name)) {
            throw new AcmException("A subgroup with this name already exists", HttpStatus.CONFLICT);
        }
        String logoUrl = request.logoUrl() == null || request.logoUrl().isBlank()
                ? null
                : RequestUtils.requireHttpUrl(request.logoUrl(), "logoUrl");
        return SubgroupResponse.from(subgroupRepository.save(Subgroup.builder()
                .name(name)
                .description(request.description())
                .logoUrl(logoUrl)
                .build()));
    }
}
