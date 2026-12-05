package com.sagar.resumeanalyzer;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

final class ModelData {
    private ModelData() {}

    static List<String[]> rows(String file) {
        var stream = Objects.requireNonNull(ModelData.class.getResourceAsStream("/model/" + file));
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            return reader.lines().filter(line -> !line.isBlank())
                    .map(line -> line.split("\t", 2)).toList();
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
