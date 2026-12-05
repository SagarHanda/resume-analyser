package com.sagar.resumeanalyzer;

import java.util.*;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Multinomial Naive Bayes with add-one smoothing on a small, balanced reference corpus. */
@Component
public class RoleClassifier {
    private static final Pattern WORD = Pattern.compile("[a-z][a-z0-9+#./-]*");
    private static final Set<String> STOP = Set.of("and","the","to","a","an","of","for","on","with",
            "in","using","use","as","or","our","you","we","will","be","work","are","is","from");
    private final Map<String, Map<String, Integer>> counts = new LinkedHashMap<>();
    private final Map<String, Integer> totals = new HashMap<>();
    private final Map<String, Integer> documents = new HashMap<>();
    private final Set<String> vocabulary = new HashSet<>();
    private final int examples;

    public RoleClassifier() {
        var rows = ModelData.rows("roles.tsv");
        examples = rows.size();
        for (var row : rows) {
            var words = counts.computeIfAbsent(row[0], ignored -> new HashMap<>());
            documents.merge(row[0], 1, Integer::sum);
            for (String token : tokens(row[1])) {
                words.merge(token, 1, Integer::sum);
                vocabulary.add(token);
                totals.merge(row[0], 1, Integer::sum);
            }
        }
    }

    private static List<String> tokens(String text) {
        return WORD.matcher(text.toLowerCase(Locale.ROOT)).results()
                .map(m -> m.group().replaceAll("[./-]+$", ""))
                .filter(token -> !STOP.contains(token)).toList();
    }

    public String predict(String description) {
        var known = tokens(description).stream().filter(vocabulary::contains).toList();
        if (known.stream().distinct().count() < 3) return "Unclassified";
        String winner = "Unclassified";
        double best = Double.NEGATIVE_INFINITY, second = Double.NEGATIVE_INFINITY;
        for (var entry : counts.entrySet()) {
            String label = entry.getKey();
            double score = Math.log((double) documents.get(label) / examples);
            int denominator = totals.get(label) + vocabulary.size();
            for (String word : known) {
                score += Math.log((entry.getValue().getOrDefault(word, 0) + 1.0) / denominator);
            }
            if (score > best) {
                second = best;
                best = score;
                winner = label;
            } else {
                second = Math.max(second, score);
            }
        }
        return best - second >= Math.log(2) ? winner : "Unclassified";
    }
}
