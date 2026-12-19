package com.devtool.ormtodto.generator;

import com.devtool.ormtodto.model.ModelField;
import com.devtool.ormtodto.model.ModelInfo;

import java.util.List;

public final class DtoGenerator {

    private DtoGenerator() {}

    public static String generate(ModelInfo model, String dtoClassName) {
        return generate(model, dtoClassName, GenOptions.defaults());
    }

    public static String generate(ModelInfo model, String dtoClassName, GenOptions options) {
        if (options == null) options = GenOptions.defaults();
        StringBuilder sb = new StringBuilder();

        boolean needField = options.useDescription && hasAnyDescription(model)
                || hasAnyOptionalWithDescription(model);
        sb.append("from pydantic import BaseModel, ConfigDict, Field\n\n\n");
        sb.append("class ").append(dtoClassName).append("(BaseModel):\n");

        List<ModelField> fields = model.fields;
        boolean hasIncluded = false;
        for (ModelField f : fields) if (f.included) hasIncluded = true;

        if (!hasIncluded) {
            sb.append("    pass\n");
        }
        for (ModelField f : fields) {
            if (!f.included) continue;
            String type = f.dtoType();
            sb.append("    ").append(f.name).append(": ").append(type);

            String desc = options.useDescription && f.comment != null ? f.comment.trim() : "";
            boolean hasDesc = !desc.isEmpty();

            if (f.optional) {
                sb.append(" | None = None");
                if (hasDesc) {
                    int idx = sb.lastIndexOf(" = None");
                    sb.replace(idx, idx + " = None".length(),
                            " = Field(default=None, description=\"" + escape(desc) + "\")");
                }
            } else if (hasDesc) {
                sb.append(" = Field(description=\"").append(escape(desc)).append("\")");
            }
            sb.append('\n');
        }

        if (options.fromAttributes) {
            sb.append("\n    model_config = ConfigDict(from_attributes=True)\n");
        }
        return sb.toString();
    }

    private static boolean hasAnyDescription(ModelInfo model) {
        for (ModelField f : model.fields) {
            if (f.included && f.comment != null && !f.comment.trim().isEmpty()) return true;
        }
        return false;
    }

    private static boolean hasAnyOptionalWithDescription(ModelInfo model) {
        return hasAnyDescription(model);
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }
}
