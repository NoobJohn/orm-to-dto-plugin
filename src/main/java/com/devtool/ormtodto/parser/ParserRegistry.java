package com.devtool.ormtodto.parser;

import com.devtool.ormtodto.model.Dialect;
import com.devtool.ormtodto.model.ModelInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ParserRegistry {

    private static final List<OrmParser> PARSERS = List.of(
            new SqlAlchemy2Parser(),
            new SqlAlchemy1Parser(),
            new DjangoParser(),
            new TortoiseParser(),
            new PeeweeParser(),
            new SqlModelParser(),
            new DataclassParser()
    );

    private static final Pattern CLASS_PATTERN =
            Pattern.compile("^\\s*class\\s+([A-Za-z_]\\w*)\\s*(?:\\(([^)]*)\\))?\\s*:");

    private ParserRegistry() {}

    public static List<OrmParser> parsers() {
        return PARSERS;
    }

    public static ModelInfo parseAtCaret(String code, int caretOffset) {
        ClassBlock block = findClassAtCaret(code, caretOffset);
        return block == null ? null : parseBlock(block);
    }

    public static ModelInfo parse(String code) {
        ClassBlock block = findFirstClass(code);
        return block == null ? null : parseBlock(block);
    }

    public static ParseResult parseWithDiagnostics(String code) {
        ClassBlock block = findFirstClass(code);
        if (block == null) return null;
        return dispatch(block);
    }

    public static class ParseResult {
        public final ModelInfo model;
        public final List<Score> scores;

        ParseResult(ModelInfo model, List<Score> scores) {
            this.model = model;
            this.scores = scores;
        }

        public String diagnostics() {
            StringBuilder sb = new StringBuilder();
            for (Score s : scores) {
                sb.append(String.format("  %-20s %d%n", s.parser.dialect().getDisplayName(), s.score));
            }
            return sb.toString();
        }
    }

    public static class Score {
        public final OrmParser parser;
        public final int score;

        Score(OrmParser parser, int score) {
            this.parser = parser;
            this.score = score;
        }
    }

    private static ModelInfo parseBlock(ClassBlock block) {
        ParseResult result = dispatch(block);
        return result == null ? null : result.model;
    }

    private static ParseResult dispatch(ClassBlock block) {
        List<String> logicalLines = new ArrayList<>();

        for (OrmParser p : PARSERS) {
            if (p instanceof AbstractOrmParser a) {
                logicalLines.addAll(a.logicalLines(block.body));
                break;
            }
        }

        List<Score> scores = new ArrayList<>();
        OrmParser best = null;
        int bestScore = Integer.MIN_VALUE;
        for (OrmParser parser : PARSERS) {
            int score = parser.detect(block.body, block.baseClasses, logicalLines);
            scores.add(new Score(parser, score));
            if (score > bestScore) {
                bestScore = score;
                best = parser;
            }
        }

        if (best == null || bestScore <= 0) {

            OrmParser fallback = PARSERS.get(PARSERS.size() - 1);
            ModelInfo model = fallback.parse(block.className, block.baseClasses, logicalLines);
            return new ParseResult(model, scores);
        }
        ModelInfo model = best.parse(block.className, block.baseClasses, logicalLines);

        if (model == null || model.fields.isEmpty()) {
            OrmParser fallback = PARSERS.get(PARSERS.size() - 1);
            ModelInfo alt = fallback.parse(block.className, block.baseClasses, logicalLines);
            if (alt != null && !alt.fields.isEmpty()) model = alt;
        }
        return new ParseResult(model, scores);
    }

    static class ClassBlock {
        final String className;
        final String baseClasses;
        final String body;
        final int startLine;

        ClassBlock(String className, String baseClasses, String body, int startLine) {
            this.className = className;
            this.baseClasses = baseClasses;
            this.body = body;
            this.startLine = startLine;
        }
    }

    private static ClassBlock findFirstClass(String code) {
        if (code == null || code.isEmpty()) return null;
        String[] lines = code.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            Matcher m = CLASS_PATTERN.matcher(lines[i]);
            if (m.matches()) {
                return buildBlock(lines, i, m);
            }
        }
        return null;
    }

    private static ClassBlock findClassAtCaret(String code, int caretOffset) {
        if (code == null || code.isEmpty()) return null;
        String[] lines = code.split("\n", -1);
        int classStart = -1;
        Matcher classMatcher = null;
        int offset = 0;
        for (int i = 0; i < lines.length; i++) {
            Matcher m = CLASS_PATTERN.matcher(lines[i]);
            if (m.matches() && offset <= caretOffset) {
                classStart = i;
                classMatcher = m;
            }
            offset += lines[i].length() + 1;
        }
        if (classStart < 0) return null;
        return buildBlock(lines, classStart, classMatcher);
    }

    private static ClassBlock buildBlock(String[] lines, int start, Matcher m) {
        String className = m.group(1);
        String baseClasses = m.group(2) == null ? "" : m.group(2).trim();
        StringBuilder body = new StringBuilder();

        int bodyStart = start;
        while (bodyStart > 0 && lines[bodyStart - 1].trim().startsWith("@")) {
            bodyStart--;
        }
        for (int i = bodyStart; i < start; i++) body.append(lines[i]).append('\n');

        int indent = leadingSpaces(lines[start]);
        for (int i = start; i < lines.length; i++) {
            String line = lines[i];
            if (i > start) {
                Matcher next = CLASS_PATTERN.matcher(line);
                if (next.matches() && leadingSpaces(line) <= indent) break;

                if (!line.trim().isEmpty() && leadingSpaces(line) == 0 && !line.trim().startsWith("#")) break;
            }
            body.append(line).append('\n');
        }
        return new ClassBlock(className, baseClasses, body.toString(), start);
    }

    private static int leadingSpaces(String s) {
        int n = 0;
        while (n < s.length() && s.charAt(n) == ' ') n++;
        return n;
    }
}
