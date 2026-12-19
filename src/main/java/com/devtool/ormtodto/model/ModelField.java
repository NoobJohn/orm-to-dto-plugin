package com.devtool.ormtodto.model;

import com.devtool.ormtodto.generator.TypeMapper;

public class ModelField {

    public final String name;

    public final String rawType;

    public String comment;

    public final boolean hasDefault;

    public final boolean optionalAnnotation;

    public final Dialect dialect;

    public boolean optional;

    public boolean included;

    public ModelField(String name, String rawType, String comment, boolean hasDefault,
                      boolean optionalAnnotation, Dialect dialect) {
        this.name = name;
        this.rawType = rawType;
        this.comment = comment;
        this.hasDefault = hasDefault;
        this.optionalAnnotation = optionalAnnotation;
        this.dialect = dialect;
        this.optional = optionalAnnotation || hasDefault;
        this.included = !isSensitive(name);
    }

    public ModelField(String name, String rawType, String comment, boolean hasDefault, boolean optionalAnnotation) {
        this(name, rawType, comment, hasDefault, optionalAnnotation, Dialect.UNKNOWN);
    }

    public static boolean isSensitive(String name) {
        if (name == null) return false;
        String n = name.toLowerCase();
        return n.contains("password") || n.contains("passwd") || n.contains("secret")
                || n.contains("token") || n.contains("private_key") || n.contains("api_key");
    }

    public String dtoType() {
        return TypeMapper.toPydantic(rawType, dialect);
    }
}
