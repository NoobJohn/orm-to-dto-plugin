package com.devtool.ormtodto;

import com.devtool.ormtodto.model.ModelInfo;
import com.devtool.ormtodto.parser.ParserRegistry;

public final class ModelParser {

    private ModelParser() {}

    public static ModelInfo parse(String code) {
        return ParserRegistry.parse(code);
    }

    public static ModelInfo parseAtCaret(String code, int caretOffset) {
        return ParserRegistry.parseAtCaret(code, caretOffset);
    }
}
