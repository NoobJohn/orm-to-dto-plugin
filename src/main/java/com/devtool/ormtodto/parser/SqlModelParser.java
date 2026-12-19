package com.devtool.ormtodto.parser;

import com.devtool.ormtodto.model.Dialect;
import com.devtool.ormtodto.model.ModelField;
import com.devtool.ormtodto.model.ModelInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SqlModelParser extends AbstractOrmParser {

    private static final Pattern FIELD = Pattern.compile(
            "^([A-Za-z_]\\w*)\\s*:\\s*([^=]+?)\\s*=\\s*Field\\s*\\((.*)\\)$");

    private static final Pattern FIELD_WITH_DEFAULT = Pattern.compile(
            "^([A-Za-z_]\\w*)\\s*:\\s*([^=]+?)\\s*=\\s*(.+)$");
    private static final Pattern FIELD_PLAIN = Pattern.compile(
            "^([A-Za-z_]\\w*)\\s*:\\s*([^=]+?)\\s*$");

    @Override
    public Dialect dialect() {
        return Dialect.SQLMODEL;
    }

    @Override
    public int detect(String classCode, String baseClasses, List<String> logicalLines) {
        int score = 0;
        boolean hasSignal = baseClasses.contains("SQLModel")
                || classCode.contains("from sqlmodel") || classCode.contains("import sqlmodel");
        if (baseClasses.contains("SQLModel")) score += 40;
        if (classCode.contains("from sqlmodel") || classCode.contains("import sqlmodel")) score += 20;

        if (!hasSignal) return 0;
        int matched = 0;
        for (String line : logicalLines) {
            String s = stripTrailingComment(line);
            if (FIELD.matcher(s).matches() || FIELD_WITH_DEFAULT.matcher(s).matches()) matched++;
        }
        score += matched * 4;
        return score;
    }

    @Override
    public ModelInfo parse(String className, String baseClasses, List<String> logicalLines) {
        List<ModelField> fields = new ArrayList<>();
        for (String line : logicalLines) {
            String s = stripTrailingComment(line);
            Matcher m = FIELD.matcher(s);
            if (m.matches()) {
                String name = m.group(1);
                String rawType = m.group(2).trim();
                String args = m.group(3);
                String comment = kwarg(args, "description");
                boolean nullable = isOptionalType(rawType) || kwargTrue(args, "nullable");
                fields.add(new ModelField(name, unwrapOptional(rawType), comment, hasDefault(args), nullable, dialect()));
                continue;
            }
            Matcher m3 = FIELD_WITH_DEFAULT.matcher(s);
            if (m3.matches()) {
                String name = m3.group(1);
                String rawType = m3.group(2).trim();
                String defaultValue = m3.group(3).trim();
                if (rawType.startsWith("ClassVar") || rawType.startsWith("Mapped[")) continue;
                boolean nullDefault = defaultValue.equalsIgnoreCase("None");
                fields.add(new ModelField(name, unwrapOptional(rawType), null, true,
                        isOptionalType(rawType) || nullDefault, dialect()));
                continue;
            }
            Matcher m2 = FIELD_PLAIN.matcher(s);
            if (m2.matches()) {
                String name = m2.group(1);
                String rawType = m2.group(2).trim();
                if (rawType.startsWith("ClassVar") || rawType.startsWith("Mapped[")) continue;
                fields.add(new ModelField(name, unwrapOptional(rawType), null, false,
                        isOptionalType(rawType), dialect()));
            }
        }
        return new ModelInfo(className, fields, dialect(), baseClasses);
    }
}
