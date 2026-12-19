package com.devtool.ormtodto.parser;

import com.devtool.ormtodto.model.Dialect;
import com.devtool.ormtodto.model.ModelField;
import com.devtool.ormtodto.model.ModelInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PeeweeParser extends AbstractOrmParser {

    private static final Pattern FIELD = Pattern.compile(
            "^([A-Za-z_]\\w*)\\s*=\\s*([A-Z]\\w*Field)\\s*\\((.*)\\)$");
    private static final Pattern FIELD_NO_ARGS = Pattern.compile(
            "^([A-Za-z_]\\w*)\\s*=\\s*([A-Z]\\w*Field)\\s*$");

    @Override
    public Dialect dialect() {
        return Dialect.PEEWEE;
    }

    @Override
    public int detect(String classCode, String baseClasses, List<String> logicalLines) {
        int score = 0;
        if (classCode.contains("from peewee") || classCode.contains("peewee.")) score += 20;
        int matched = 0;
        for (String line : logicalLines) {
            String s = stripTrailingComment(line);
            if (FIELD.matcher(s).matches() || FIELD_NO_ARGS.matcher(s).matches()) matched++;
        }
        score += matched * 4;

        if (classCode.contains("models.") || classCode.contains("fields.")) score -= 20;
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
                String fieldType = m.group(2);
                String args = m.group(3);
                String comment = kwarg(args, "help_text");
                boolean nullable = kwargTrue(args, "null");
                fields.add(new ModelField(name, fieldType, comment, hasDefault(args), nullable, dialect()));
                continue;
            }
            Matcher m2 = FIELD_NO_ARGS.matcher(s);
            if (m2.matches()) {
                fields.add(new ModelField(m2.group(1), m2.group(2), null, false, false, dialect()));
            }
        }
        return new ModelInfo(className, fields, dialect(), baseClasses);
    }
}
