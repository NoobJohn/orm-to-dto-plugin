package com.devtool.ormtodto.validation;

import java.io.File;
import java.util.Set;

public final class Validators {

    public static final int MAX_NAME_LENGTH = 80;
    private static final Set<String> PYTHON_KEYWORDS = Set.of(
            "False", "None", "True", "and", "as", "assert", "async", "await", "break", "class",
            "continue", "def", "del", "elif", "else", "except", "finally", "for", "from", "global",
            "if", "import", "in", "is", "lambda", "nonlocal", "not", "or", "pass", "raise",
            "return", "try", "while", "with", "yield", "match", "case");

    private Validators() {}

    public static String validateClassName(String name) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) return "类名不能为空。";
        if (n.length() > MAX_NAME_LENGTH) return "类名过长（最多 " + MAX_NAME_LENGTH + " 个字符）。";
        if (!n.matches("[A-Za-z_]\\w*")) return "类名不合法：只能包含字母、数字、下划线，且不能以数字开头。";
        if (PYTHON_KEYWORDS.contains(n)) return "类名不能使用 Python 关键字：" + n;
        return null;
    }

    public static String validateFieldName(String name) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) return "字段名不能为空。";
        if (!n.matches("[A-Za-z_]\\w*")) return "字段名不合法：" + n;
        if (PYTHON_KEYWORDS.contains(n)) return "字段名是 Python 关键字：" + n;
        return null;
    }

    public static String validateFileName(String name) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) return "文件名不能为空。";
        if (n.contains("/") || n.contains("\\")) return "文件名不能包含路径分隔符。";
        if (n.length() > MAX_NAME_LENGTH) return "文件名过长。";
        String stem = n.endsWith(".py") ? n.substring(0, n.length() - 3) : n;
        if (!stem.matches("[A-Za-z_]\\w*")) return "文件名只能包含字母、数字、下划线，且不能以数字开头。";
        return null;
    }

    public static String normalizeFileName(String name) {
        String n = name == null ? "" : name.trim();
        return n.endsWith(".py") ? n : n + ".py";
    }

    public static String validateDirectory(String dir) {
        String d = dir == null ? "" : dir.trim();
        if (d.isEmpty()) return "请先选择目标目录。";
        if (d.indexOf('\0') >= 0) return "目录路径包含非法字符。";
        File f = new File(d);
        if (f.exists() && !f.isDirectory()) return "目标路径不是目录：" + d;
        return null;
    }
}
