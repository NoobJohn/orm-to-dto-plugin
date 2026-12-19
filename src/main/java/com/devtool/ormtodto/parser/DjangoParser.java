package com.devtool.ormtodto.parser;

import com.devtool.ormtodto.model.Dialect;
import com.devtool.ormtodto.model.ModelField;
import com.devtool.ormtodto.model.ModelInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DjangoParser extends AbstractOrmParser {

    private static final Pattern FIELD = Pattern.compile(
            "^([A-Za-z_]\\w*)\\s*=\\s*models\\.([A-Za-z_]\\w*)\\s*\\((.*)\\)$");

    @Override
    public Dialect dialect() {
        return Dialect.DJANGO;
    }

    @Override
    public int detect(String classCode, String baseClasses, List<String> logicalLines) {
        int score = 0;
        if (baseClasses.contains("models.Model")) score += 40;
        if (classCode.contains("models.")) score += 15;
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

            String comment = kwarg(args, "help_text");
            if (comment == null) comment = kwarg(args, "verbose_name");
            boolean nullable = kwargTrue(args, "null") || kwargTrue(args, "blank");
            fields.add(new ModelField(name, fieldType, comment, hasDefault(args), nullable, dialect()));
        }
        return new ModelInfo(className, fields, dialect(), baseClasses);
    }
}
