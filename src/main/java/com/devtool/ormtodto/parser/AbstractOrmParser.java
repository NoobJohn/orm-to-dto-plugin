package com.devtool.ormtodto.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public abstract class AbstractOrmParser implements OrmParser {

    protected List<String> logicalLines(String classCode) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int depth = 0;
        for (String line : classCode.split("\n", -1)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            current.append(trimmed).append(' ');
            depth += countUnquoted(line, '(', ')') + countUnquoted(line, '[', ']') + countUnquoted(line, '{', '}');
            if (depth <= 0) {
                result.add(current.toString().trim());
                current.setLength(0);
                depth = 0;
            }
        }
        if (current.length() > 0) result.add(current.toString().trim());
        return result;
    }

    protected int countUnquoted(String s, char open, char close) {
        int delta = 0;
        char quote = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (quote != 0) {
                if (c == quote && (i == 0 || s.charAt(i - 1) != '\\')) quote = 0;
                continue;
            }
            if (c == '"' || c == '\'') quote = c;
            else if (c == open) delta++;
            else if (c == close) delta--;
        }
        return delta;
    }

    protected String argsOf(String call, String funcName) {
        int idx = call.indexOf(funcName);
        if (idx < 0) return "";
        int open = call.indexOf('(', idx);
        if (open < 0) return "";
        int depth = 0;
        char quote = 0;
        for (int i = open; i < call.length(); i++) {
            char c = call.charAt(i);
            if (quote != 0) {
                if (c == quote && (i == 0 || call.charAt(i - 1) != '\\')) quote = 0;
                continue;
            }
            if (c == '"' || c == '\'') quote = c;
            else if (c == '(') depth++;
            else if (c == ')') {
                depth--;
                if (depth == 0) return call.substring(open + 1, i);
            }
        }
        return "";
    }

    protected String kwarg(String args, String key) {
        Pattern p = Pattern.compile("\\b" + Pattern.quote(key) + "\\s*=\\s*([\"'])(.*?)\\1");
        Matcher m = p.matcher(args);
        if (m.find()) return m.group(2);
        Pattern p2 = Pattern.compile("\\b" + Pattern.quote(key) + "\\s*=\\s*([^,)\\s]+)");
        Matcher m2 = p2.matcher(args);
        if (m2.find()) return m2.group(1);
        return null;
    }

    protected boolean kwargTrue(String args, String key) {
        String v = kwarg(args, key);
        return v != null && v.equalsIgnoreCase("True");
    }

    protected boolean hasDefault(String args) {
        return Pattern.compile("\\b(default|server_default|db_default|auto_now_add|auto_now)\\s*=")
                .matcher(args).find();
    }

    protected boolean isOptionalType(String rawType) {
        if (rawType == null) return false;
        String t = rawType.trim();
        return t.startsWith("Optional[")
                || (t.startsWith("Union[") && t.contains("None"))
                || t.contains("| None") || t.contains("None |");
    }

    protected String unwrapOptional(String rawType) {
        if (rawType == null) return "str";
        String t = rawType.trim();
        if (t.startsWith("Optional[") && t.endsWith("]")) {
            return t.substring("Optional[".length(), t.length() - 1).trim();
        }
        return t;
    }

    protected String unwrapMapped(String rawType) {
        if (rawType == null) return "str";
        String t = rawType.trim();
        if (t.startsWith("Mapped[") && t.endsWith("]")) {
            return t.substring("Mapped[".length(), t.length() - 1).trim();
        }
        return t;
    }

    protected boolean isFieldCandidate(String line) {
        String t = line.trim();
        if (t.isEmpty() || t.startsWith("#") || t.startsWith("__")) return false;
        if (t.startsWith("def ") || t.startsWith("async def ") || t.startsWith("@")) return false;
        if (t.startsWith("class ")) return false;
        return true;
    }

    protected String stripTrailingComment(String line) {

        int idx = line.indexOf("  #");
        return idx >= 0 ? line.substring(0, idx).trim() : line.trim();
    }
}
