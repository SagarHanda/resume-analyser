package com.sagar.resumeanalyzer;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class AnalysisService {
    public record Evidence(String skill, String excerpt) {}
    public record Report(Integer coverage, int requiredCount, String roleFamily, List<String> matchingSkills,
            List<String> missingSkills, List<String> additionalSkills, List<Evidence> evidence) {}
    private record Skill(String name, Pattern pattern) {}
    private final List<Skill> skills;
    private final RoleClassifier classifier;

    public AnalysisService(RoleClassifier classifier) {
        this.classifier = classifier;
        skills = ModelData.rows("skills.tsv").stream().map(row -> {
            var alternatives = Arrays.stream(row[1].split("\\|"))
                    .sorted(Comparator.comparingInt(String::length).reversed())
                    .map(alias -> Arrays.stream(alias.split(" ")).map(Pattern::quote)
                            .collect(Collectors.joining("[\\s\\p{Zs}]+")))
                    .collect(Collectors.joining("|"));
            var pattern = Pattern.compile("(?<![\\p{L}\\p{N}_])(?:" + alternatives + ")(?![\\p{L}\\p{N}_+#])",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
            return new Skill(row[0], pattern);
        }).toList();
    }

    public Report analyze(String resume, String description) {
        var matches = new ArrayList<String>();
        var missing = new ArrayList<String>();
        var extra = new ArrayList<String>();
        var evidence = new ArrayList<Evidence>();
        for (var skill : skills) {
            boolean required = skill.pattern.matcher(description).find();
            var occurrence = skill.pattern.matcher(resume);
            if (occurrence.find()) {
                if (required) {
                    matches.add(skill.name);
                    int start = Math.max(resume.lastIndexOf('\n', occurrence.start()) + 1, occurrence.start() - 85);
                    int lineEnd = resume.indexOf('\n', occurrence.end());
                    int end = Math.min(lineEnd < 0 ? resume.length() : lineEnd, occurrence.end() + 105);
                    evidence.add(new Evidence(skill.name, resume.substring(start, end).strip()));
                } else {
                    extra.add(skill.name);
                }
            } else if (required) {
                missing.add(skill.name);
            }
        }
        int count = matches.size() + missing.size();
        Integer coverage = count == 0 ? null : Math.round(100f * matches.size() / count);
        return new Report(coverage, count, classifier.predict(description), matches, missing, extra, evidence);
    }
}
