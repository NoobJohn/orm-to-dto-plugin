package com.devtool.ormtodto.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ModelInfo {
    public final String className;
    public final List<ModelField> fields;

    public final Dialect dialect;

    public final String baseClasses;

    public ModelInfo(String className, List<ModelField> fields, Dialect dialect, String baseClasses) {
        this.className = className;
        this.fields = fields == null ? new ArrayList<>() : new ArrayList<>(fields);
        this.dialect = dialect == null ? Dialect.UNKNOWN : dialect;
        this.baseClasses = baseClasses == null ? "" : baseClasses;
    }

    public ModelInfo(String className, List<ModelField> fields) {
        this(className, fields, Dialect.UNKNOWN, "");
    }

    public List<ModelField> getFields() {
        return Collections.unmodifiableList(fields);
    }
}
