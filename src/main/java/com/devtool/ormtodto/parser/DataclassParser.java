package com.devtool.ormtodto.parser;

import com.devtool.ormtodto.model.Dialect;
import com.devtool.ormtodto.model.ModelField;
import com.devtool.ormtodto.model.ModelInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DataclassParser extends AbstractOrmParser {

    private static final Pattern FIELD = Pattern.compile(
            "^([A-Za-z_]\\w*)\\s*:\\s*([^=]+?)\\s*=\\s*field\\s*\\((.*)\\)$");

    private static final Pattern FIELD_WITH_DEFAULT = Pattern.compile(
            "^([A-Za-z_]\\w*)\\s*:\\s*([^=]+?)\\s*=\\s*(.+)$");
    private static final Pattern FIELD_PLAIN = Pattern.compile(
            "^([A-Za-z_]\\w*)\\s*:\\s*([^=]+?)\\s*$");

    @Override
    public Dialect dialect() {
        return Dialect.DATACLASS;
    }

    @Override
    public int detect(String classCode, String baseClasses, List<String> logicalLines) {
        int score = 0;

        if (classCode.contains("@dataclass") || classCode.contains("@attrs")) score += 20;
        int matched = 0;
        for (String line : logicalLines) {
            String s = stripTrailingComment(line);
            if (isFieldLine(s)) matched++;
        }
        score += matched * 3;

        if (classCode.contains("Mapped[") || classCode.contains("Column(")
                || classCode.contains("models.") || classCode.contains("fields.")
                || classCode.contains("Field(")) {
            score -= 15;
        }
        return score;
    }

    private boolean isFieldLine(String s) {
        return FIELD.matcher(s).matches() || FIELD_WITH_DEFAULT.matcher(s).matches()
                || FIELD_PLAIN.matcher(s).matches();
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
                String comment = kwarg(args, "metadata");
                boolean nullable = isOptionalType(rawType) || hasDefault(args)
                        || kwargTrue(args, "default");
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
                if (rawType.startsWith("ClassVar") || rawType.startsWith("Mapped[")
                        || rawType.contains("->")) continue;
                fields.add(new ModelField(name, unwrapOptional(rawType), null, false,
                        isOptionalType(rawType), dialect()));
            }
        }
        return new ModelInfo(className, fields, dialect(), baseClasses);
    }
}
