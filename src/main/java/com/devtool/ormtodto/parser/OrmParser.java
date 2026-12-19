package com.devtool.ormtodto.parser;

import com.devtool.ormtodto.model.Dialect;
import com.devtool.ormtodto.model.ModelInfo;

import java.util.List;

public interface OrmParser {

    Dialect dialect();

    int detect(String classCode, String baseClasses, List<String> logicalLines);

    ModelInfo parse(String className, String baseClasses, List<String> logicalLines);
}
