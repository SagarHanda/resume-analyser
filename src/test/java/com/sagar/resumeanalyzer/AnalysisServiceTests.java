package com.sagar.resumeanalyzer;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AnalysisServiceTests {
    private final AnalysisService service = new AnalysisService(new RoleClassifier());

    @Test void recognizesAliasesAndCountsEachSkillOnce() {
        var report = service.analyze("Tools: Java, postgres and Git. Java again.", "Java, PostgreSQL and Docker");
        assertEquals(67, report.coverage());
        assertEquals(List.of("Java", "PostgreSQL"), report.matchingSkills());
        assertEquals(List.of("Docker"), report.missingSkills());
        assertEquals(List.of("Git"), report.additionalSkills());
        assertTrue(report.evidence().get(1).excerpt().contains("postgres"));
    }

    @Test void distinguishesRelatedTermsAndPunctuation() {
        var report = service.analyze("JavaScript, GitHub, C++ and C#", "Java / Git / C++ / C#");
        assertEquals(List.of("C++", "C#"), report.matchingSkills());
        assertEquals(List.of("Java", "Git"), report.missingSkills());
    }

    @Test void handlesAnUnknownRoleWithoutMisleadingScore() {
        var report = service.analyze("Java", "Garden maintenance");
        assertNull(report.coverage());
        assertEquals("Unclassified", report.roleFamily());
    }

    @Test void identifiesBackendRole() {
        var report = service.analyze("Java developer", "Backend developer working on Java Spring Boot services and REST APIs");
        assertEquals("Backend engineering", report.roleFamily());
    }

    @Test void handlesZeroAndFullCoverageAndLineBreaks() {
        assertEquals(0, service.analyze("Designer", "Java").coverage());
        var report = service.analyze("built Spring\nBoot services", "spring boot");
        assertEquals(100, report.coverage());
        assertTrue(report.evidence().getFirst().excerpt().contains("Spring\nBoot"));
    }
}
