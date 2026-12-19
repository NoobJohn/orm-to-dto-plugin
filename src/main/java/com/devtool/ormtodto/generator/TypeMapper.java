package com.devtool.ormtodto.generator;

import com.devtool.ormtodto.model.Dialect;

import java.util.LinkedHashMap;
import java.util.Map;

public final class TypeMapper {

    private static final Map<String, String> SQLA_TYPES = new LinkedHashMap<>();
    private static final Map<String, String> DJANGO_TYPES = new LinkedHashMap<>();
    private static final Map<String, String> TORTOISE_TYPES = new LinkedHashMap<>();
    private static final Map<String, String> PEEWEE_TYPES = new LinkedHashMap<>();

    static {

        put(SQLA_TYPES, "Integer", "int");
        put(SQLA_TYPES, "SmallInteger", "int");
        put(SQLA_TYPES, "BigInteger", "int");
        put(SQLA_TYPES, "String", "str");
        put(SQLA_TYPES, "Unicode", "str");
        put(SQLA_TYPES, "Text", "str");
        put(SQLA_TYPES, "UnicodeText", "str");
        put(SQLA_TYPES, "Boolean", "bool");
        put(SQLA_TYPES, "Float", "float");
        put(SQLA_TYPES, "Numeric", "Decimal");
        put(SQLA_TYPES, "DECIMAL", "Decimal");
        put(SQLA_TYPES, "DateTime", "datetime");
        put(SQLA_TYPES, "Date", "date");
        put(SQLA_TYPES, "Time", "time");
        put(SQLA_TYPES, "LargeBinary", "bytes");
        put(SQLA_TYPES, "BLOB", "bytes");
        put(SQLA_TYPES, "JSON", "dict");
        put(SQLA_TYPES, "Uuid", "str");
        put(SQLA_TYPES, "UUID", "str");

        put(DJANGO_TYPES, "CharField", "str");
        put(DJANGO_TYPES, "TextField", "str");
        put(DJANGO_TYPES, "SlugField", "str");
        put(DJANGO_TYPES, "EmailField", "str");
        put(DJANGO_TYPES, "URLField", "str");
        put(DJANGO_TYPES, "UUIDField", "str");
        put(DJANGO_TYPES, "FilePathField", "str");
        put(DJANGO_TYPES, "GenericIPAddressField", "str");
        put(DJANGO_TYPES, "IntegerField", "int");
        put(DJANGO_TYPES, "BigIntegerField", "int");
        put(DJANGO_TYPES, "SmallIntegerField", "int");
        put(DJANGO_TYPES, "PositiveIntegerField", "int");
        put(DJANGO_TYPES, "PositiveBigIntegerField", "int");
        put(DJANGO_TYPES, "PositiveSmallIntegerField", "int");
        put(DJANGO_TYPES, "AutoField", "int");
        put(DJANGO_TYPES, "BigAutoField", "int");
        put(DJANGO_TYPES, "BooleanField", "bool");
        put(DJANGO_TYPES, "NullBooleanField", "bool");
        put(DJANGO_TYPES, "DecimalField", "Decimal");
        put(DJANGO_TYPES, "FloatField", "float");
        put(DJANGO_TYPES, "DateTimeField", "datetime");
        put(DJANGO_TYPES, "DateField", "date");
        put(DJANGO_TYPES, "TimeField", "time");
        put(DJANGO_TYPES, "DurationField", "timedelta");
        put(DJANGO_TYPES, "JSONField", "dict");
        put(DJANGO_TYPES, "BinaryField", "bytes");
        put(DJANGO_TYPES, "ForeignKey", "int");
        put(DJANGO_TYPES, "OneToOneField", "int");
        put(DJANGO_TYPES, "ManyToManyField", "list");

        put(TORTOISE_TYPES, "IntField", "int");
        put(TORTOISE_TYPES, "BigIntField", "int");
        put(TORTOISE_TYPES, "SmallIntField", "int");
        put(TORTOISE_TYPES, "CharField", "str");
        put(TORTOISE_TYPES, "TextField", "str");
        put(TORTOISE_TYPES, "BooleanField", "bool");
        put(TORTOISE_TYPES, "DecimalField", "Decimal");
        put(TORTOISE_TYPES, "FloatField", "float");
        put(TORTOISE_TYPES, "DatetimeField", "datetime");
        put(TORTOISE_TYPES, "DateField", "date");
        put(TORTOISE_TYPES, "TimeField", "time");
        put(TORTOISE_TYPES, "TimedeltaField", "timedelta");
        put(TORTOISE_TYPES, "JSONField", "dict");
        put(TORTOISE_TYPES, "UUIDField", "str");
        put(TORTOISE_TYPES, "ForeignKeyField", "int");
        put(TORTOISE_TYPES, "OneToOneField", "int");
        put(TORTOISE_TYPES, "ManyToManyField", "list");

        put(PEEWEE_TYPES, "AutoField", "int");
        put(PEEWEE_TYPES, "BigAutoField", "int");
        put(PEEWEE_TYPES, "IntegerField", "int");
        put(PEEWEE_TYPES, "BigIntegerField", "int");
        put(PEEWEE_TYPES, "SmallIntegerField", "int");
        put(PEEWEE_TYPES, "CharField", "str");
        put(PEEWEE_TYPES, "FixedCharField", "str");
        put(PEEWEE_TYPES, "TextField", "str");
        put(PEEWEE_TYPES, "BooleanField", "bool");
        put(PEEWEE_TYPES, "DecimalField", "Decimal");
        put(PEEWEE_TYPES, "FloatField", "float");
        put(PEEWEE_TYPES, "DoubleField", "float");
        put(PEEWEE_TYPES, "DateTimeField", "datetime");
        put(PEEWEE_TYPES, "DateField", "date");
        put(PEEWEE_TYPES, "TimeField", "time");
        put(PEEWEE_TYPES, "TimestampField", "int");
        put(PEEWEE_TYPES, "BlobField", "bytes");
        put(PEEWEE_TYPES, "UUIDField", "str");
        put(PEEWEE_TYPES, "IPField", "str");
        put(PEEWEE_TYPES, "JSONField", "dict");
        put(PEEWEE_TYPES, "ForeignKeyField", "int");
    }

    private TypeMapper() {}

    private static void put(Map<String, String> m, String k, String v) {
        m.put(k, v);
    }

    public static String toPydantic(String rawType, Dialect dialect) {
        String t = rawType == null ? "str" : rawType.trim();

        Map<String, String> table = switch (dialect) {
            case SQLALCHEMY_1 -> SQLA_TYPES;
            case DJANGO -> DJANGO_TYPES;
            case TORTOISE -> TORTOISE_TYPES;
            case PEEWEE -> PEEWEE_TYPES;
            default -> null;
        };
        if (table != null) {
            String core = stripGeneric(t);
            String mapped = table.get(core);
            if (mapped != null) return mapped;
        }

        t = stripOptional(t);
        t = unwrapMapped(t);
        String core = stripGeneric(t);

        return normalizePython(core);
    }

    private static String stripGeneric(String s) {
        if (s == null) return "";
        int idx = s.indexOf('(');
        return (idx >= 0 ? s.substring(0, idx) : s).trim();
    }

    private static String unwrapMapped(String s) {
        if (s.startsWith("Mapped[") && s.endsWith("]")) {
            return s.substring("Mapped[".length(), s.length() - 1).trim();
        }
        return s;
    }

    private static String stripOptional(String s) {
        if (s == null) return "str";
        s = s.trim();
        if (s.startsWith("Optional[") && s.endsWith("]")) {
            return s.substring("Optional[".length(), s.length() - 1).trim();
        }
        if (s.startsWith("Union[") && s.endsWith("]")) {
            String inner = s.substring("Union[".length(), s.length() - 1);
            for (String part : inner.split(",")) {
                String p = part.trim();
                if (!p.equals("None") && !p.equals("type(None)")) return p;
            }
        }

        if (s.contains("|")) {
            for (String part : s.split("\\|")) {
                String p = part.trim();
                if (!p.equals("None") && !p.isEmpty()) return p;
            }
        }
        return s;
    }

    private static String normalizePython(String t) {
        return switch (t) {

            case "str", "int", "float", "bool", "bytes", "dict", "list", "set", "tuple" -> t;
            case "datetime", "date", "time", "timedelta", "Decimal", "UUID" -> t;

            case "Dict" -> "dict";
            case "List" -> "list";
            case "Set" -> "set";
            case "Tuple" -> "tuple";
            case "Any", "object", "None" -> "str";

            default -> isLowercaseBuiltin(t) ? t : "str";
        };
    }

    private static boolean isLowercaseBuiltin(String t) {
        return t.matches("[a-z_][A-Za-z0-9_]*");
    }
}
