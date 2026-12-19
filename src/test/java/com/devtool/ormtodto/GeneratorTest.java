package com.devtool.ormtodto;

import com.devtool.ormtodto.generator.DtoGenerator;
import com.devtool.ormtodto.model.Dialect;
import com.devtool.ormtodto.model.ModelField;
import com.devtool.ormtodto.model.ModelInfo;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GeneratorTest {

    private static ModelInfo sampleModel() {
        List<ModelField> fields = List.of(
                new ModelField("id", "int", null, false, false, Dialect.SQLALCHEMY_2),
                new ModelField("username", "str", "用户名", false, false, Dialect.SQLALCHEMY_2),
                new ModelField("password", "str", "密码", false, false, Dialect.SQLALCHEMY_2),
                new ModelField("email", "str", null, false, true, Dialect.SQLALCHEMY_2),
                new ModelField("status", "int", null, false, false, Dialect.SQLALCHEMY_2)
        );
        return new ModelInfo("User", fields, Dialect.SQLALCHEMY_2, "Base");
    }

    @Test
    void shouldGenerateExpectedFormat() {
        String out = DtoGenerator.generate(sampleModel(), "UserResponseDto");
        assertTrue(out.contains("from pydantic import BaseModel, ConfigDict, Field"));
        assertTrue(out.contains("class UserResponseDto(BaseModel):"));
        assertTrue(out.contains("    id: int\n"));
        assertTrue(out.contains("    username: str = Field(description=\"用户名\")"));
        assertTrue(out.contains("    email: str | None = None"));
        assertTrue(out.contains("    status: int"));
        assertTrue(out.contains("model_config = ConfigDict(from_attributes=True)"));
        assertFalse(out.contains("password"), "敏感字段不应出现在输出中");
    }

    @Test
    void optionalWithoutComment_shouldUseSimpleDefault() {
        ModelInfo m = new ModelInfo("X", List.of(
                new ModelField("nickname", "str", null, false, true, Dialect.SQLALCHEMY_2)
        ));
        String out = DtoGenerator.generate(m, "XDto");
        assertTrue(out.contains("    nickname: str | None = None"));
    }

    @Test
    void emptyIncludedFields_shouldGeneratePass() {
        ModelField f = new ModelField("password", "str", "密码", false, false, Dialect.SQLALCHEMY_2);
        ModelInfo m = new ModelInfo("X", List.of(f));
        String out = DtoGenerator.generate(m, "XDto");
        assertTrue(out.contains("    pass"));
    }

    @Test
    void shouldEscapeQuotesInDescription() {
        ModelInfo m = new ModelInfo("X", List.of(
                new ModelField("name", "str", "他说\"你好\"", false, false, Dialect.SQLALCHEMY_2)
        ));
        String out = DtoGenerator.generate(m, "XDto");
        assertTrue(out.contains("description=\"他说\\\"你好\\\"\""));
    }

    @Test
    void excludedField_shouldNotAppear() {
        ModelField f = new ModelField("secret", "str", "密钥", false, false, Dialect.SQLALCHEMY_2);
        assertFalse(f.included);
        ModelInfo m = new ModelInfo("X", List.of(f));
        assertFalse(DtoGenerator.generate(m, "XDto").contains("secret"));
    }
}
