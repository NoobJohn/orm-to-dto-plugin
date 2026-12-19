package com.devtool.ormtodto.parser;

import com.devtool.ormtodto.model.Dialect;
import com.devtool.ormtodto.model.ModelField;
import com.devtool.ormtodto.model.ModelInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SqlAlchemy2Parser extends AbstractOrmParser {

    private static final Pattern FIELD = Pattern.compile(
            "^([A-Za-z_]\\w*)\\s*:\\s*Mapped\\[(.+)\\]\\s*=\\s*mapped_column\\s*\\((.*)\\)$");
    private static final Pattern FIELD_NO_COLUMN = Pattern.compile(
            "^([A-Za-z_]\\w*)\\s*:\\s*Mapped\\[(.+)\\]\\s*$");

    @Override
    public Dialect dialect() {
        return Dialect.SQLALCHEMY_2;
    }

    @Override
    public int detect(String classCode, String baseClasses, List<String> logicalLines) {
        int score = 0;
        if (classCode.contains("Mapped[")) score += 30;
        if (classCode.contains("mapped_column")) score += 30;
        for (String line : logicalLines) {
            if (FIELD.matcher(line).matches() || FIELD_NO_COLUMN.matcher(line).matches()) score += 5;
        }
        return score;
    }

    @Override
    public ModelInfo parse(String className, String baseClasses, List<String> logicalLines) {
        List<ModelField> fields = new ArrayList<>();
        for (String line : logicalLines) {
            line = stripTrailingComment(line);
            Matcher m = FIELD.matcher(line);
            if (m.matches()) {
                String name = m.group(1);
                String rawType = m.group(2).trim();
                String args = m.group(3);
                String comment = kwarg(args, "comment");
                fields.add(new ModelField(name, rawType, comment, hasDefault(args),
                        isOptionalType(rawType), dialect()));
                continue;
            }
            Matcher m2 = FIELD_NO_COLUMN.matcher(line);
            if (m2.matches()) {
                String name = m2.group(1);
                String rawType = m2.group(2).trim();
                fields.add(new ModelField(name, rawType, null, false, isOptionalType(rawType), dialect()));
            }
        }
        return new ModelInfo(className, fields, dialect(), baseClasses);
    }
}
