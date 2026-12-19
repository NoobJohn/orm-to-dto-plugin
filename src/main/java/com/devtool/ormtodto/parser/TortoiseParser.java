package com.devtool.ormtodto.parser;

import com.devtool.ormtodto.model.Dialect;
import com.devtool.ormtodto.model.ModelField;
import com.devtool.ormtodto.model.ModelInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TortoiseParser extends AbstractOrmParser {

    private static final Pattern FIELD = Pattern.compile(
            "^([A-Za-z_]\\w*)\\s*=\\s*fields\\.([A-Za-z_]\\w*)\\s*\\((.*)\\)$");

    @Override
    public Dialect dialect() {
        return Dialect.TORTOISE;
    }

    @Override
    public int detect(String classCode, String baseClasses, List<String> logicalLines) {
        int score = 0;
        if (classCode.contains("from tortoise") || classCode.contains("tortoise.")) score += 20;
        if (baseClasses.equals("Model") || baseClasses.contains("models.Model")) score += 10;
        for (String line : logicalLines) {
            if (FIELD.matcher(stripTrailingComment(line)).matches()) score += 5;
        }
        return score;
    }

    @Override
    public ModelInfo parse(String className, String baseClasses, List<String> logicalLines) {
        List<ModelField> fields = new ArrayList<>();
        for (String line : logicalLines) {
            Matcher m = FIELD.matcher(stripTrailingComment(line));
            if (!m.matches()) continue;
            String name = m.group(1);
            String fieldType = m.group(2);
            String args = m.group(3);
            String comment = kwarg(args, "description");
            boolean nullable = kwargTrue(args, "null");
            fields.add(new ModelField(name, fieldType, comment, hasDefault(args), nullable, dialect()));
        }
        return new ModelInfo(className, fields, dialect(), baseClasses);
    }
}
