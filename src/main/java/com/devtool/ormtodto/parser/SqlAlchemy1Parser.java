package com.devtool.ormtodto.parser;

import com.devtool.ormtodto.model.Dialect;
import com.devtool.ormtodto.model.ModelField;
import com.devtool.ormtodto.model.ModelInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SqlAlchemy1Parser extends AbstractOrmParser {

    private static final Pattern FIELD = Pattern.compile(
            "^([A-Za-z_]\\w*)\\s*=\\s*Column\\s*\\((.*)\\)$");

    @Override
    public Dialect dialect() {
        return Dialect.SQLALCHEMY_1;
    }

    @Override
    public int detect(String classCode, String baseClasses, List<String> logicalLines) {
        int score = 0;
        if (classCode.contains("Column(")) score += 40;
        for (String line : logicalLines) {
            if (FIELD.matcher(stripTrailingComment(line)).matches()) score += 5;
        }

        if (classCode.contains("mapped_column")) score -= 25;
        return score;
    }

    @Override
    public ModelInfo parse(String className, String baseClasses, List<String> logicalLines) {
        List<ModelField> fields = new ArrayList<>();
        for (String line : logicalLines) {
            Matcher m = FIELD.matcher(stripTrailingComment(line));
            if (!m.matches()) continue;
            String name = m.group(1);
            String args = m.group(2).trim();

            String rawType = firstArg(args);
            String comment = kwarg(args, "comment");

            boolean nullable = kwargTrue(args, "nullable");
            fields.add(new ModelField(name, rawType, comment, hasDefault(args), nullable, dialect()));
        }
        return new ModelInfo(className, fields, dialect(), baseClasses);
    }

    private String firstArg(String args) {
        if (args == null || args.isEmpty()) return "str";
        int depth = 0;
        char quote = 0;
        for (int i = 0; i < args.length(); i++) {
            char c = args.charAt(i);
            if (quote != 0) {
                if (c == quote && (i == 0 || args.charAt(i - 1) != '\\')) quote = 0;
                continue;
            }
            if (c == '"' || c == '\'') quote = c;
            else if (c == '(') depth++;
            else if (c == ')') depth--;
            else if (c == ',' && depth == 0) return args.substring(0, i).trim();
        }
        return args.trim();
    }
}
