package com.pecacm.backend.util;

import com.pecacm.backend.exception.AcmException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TeamMatchingUtilsTest {

    @Test
    void normalizeSkills_trimsLowercasesAndDeduplicates() {
        Set<String> result = TeamMatchingUtils.normalizeSkills(
                List.of(" ML ", "Backend", "ml", "UI/UX"),
                true,
                "skills"
        );
        assertEquals(Set.of("ml", "backend", "ui/ux"), result);
    }

    @Test
    void normalizeSkills_rejectsEmptyWhenRequired() {
        AcmException ex = assertThrows(AcmException.class,
                () -> TeamMatchingUtils.normalizeSkills(List.of(), true, "skills"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void normalizeSkills_rejectsBlankEntry() {
        AcmException ex = assertThrows(AcmException.class,
                () -> TeamMatchingUtils.normalizeSkills(List.of("ml", "  "), true, "skills"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void normalizeSkillFilter_handlesCommaSeparatedAndMultipleParams() {
        Set<String> result = TeamMatchingUtils.normalizeSkillFilter(List.of("ML, Web Dev", "DSA", "ml"));
        assertEquals(Set.of("ml", "web dev", "dsa"), result);
    }

    @Test
    void pageRequest_validatesBoundsAndDefaults() {
        PageRequest defaults = TeamMatchingUtils.pageRequest(null, null, Sort.unsorted());
        assertEquals(0, defaults.getPageNumber());
        assertEquals(TeamMatchingUtils.DEFAULT_PAGE_SIZE, defaults.getPageSize());

        AcmException negativeOffset = assertThrows(AcmException.class,
                () -> TeamMatchingUtils.pageRequest(-1, 10, Sort.unsorted()));
        assertEquals(HttpStatus.BAD_REQUEST, negativeOffset.getStatus());

        AcmException oversizedPage = assertThrows(AcmException.class,
                () -> TeamMatchingUtils.pageRequest(0, TeamMatchingUtils.MAX_PAGE_SIZE + 1, Sort.unsorted()));
        assertEquals(HttpStatus.BAD_REQUEST, oversizedPage.getStatus());
    }
}
