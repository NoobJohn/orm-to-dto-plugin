package com.devtool.ormtodto;

import com.devtool.ormtodto.validation.Validators;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ValidationTest {

    @Test
    void className_validation() {
        assertNull(Validators.validateClassName("UserResponseDto"));
        assertNull(Validators.validateClassName("_Private"));
        assertNotNull(Validators.validateClassName("123Bad"));
        assertNotNull(Validators.validateClassName("bad-name"));
        assertNotNull(Validators.validateClassName("class"));
        assertNotNull(Validators.validateClassName(""));
    }

    @Test
    void fieldName_validation() {
        assertNull(Validators.validateFieldName("user_name"));
        assertNotNull(Validators.validateFieldName("user-name"));
        assertNotNull(Validators.validateFieldName("for"));
    }

    @Test
    void fileName_validationAndNormalization() {
        assertNull(Validators.validateFileName("UserDto.py"));
        assertNull(Validators.validateFileName("UserDto"));
        assertNotNull(Validators.validateFileName("../bad.py"));
        assertNotNull(Validators.validateFileName("1bad.py"));
        assertEquals("UserDto.py", Validators.normalizeFileName("UserDto"));
        assertEquals("UserDto.py", Validators.normalizeFileName("UserDto.py"));
    }

    @Test
    void directory_validation() {
        assertNull(Validators.validateDirectory("C:/temp"));
        assertNotNull(Validators.validateDirectory(""));
    }
}
