package com.devtool.ormtodto.model;

public enum Dialect {
    SQLALCHEMY_2("SQLAlchemy 2.0", "Mapped[...] / mapped_column()"),
    SQLALCHEMY_1("SQLAlchemy 1.x", "Column()"),
    DJANGO("Django ORM", "models.XxxField()"),
    TORTOISE("Tortoise ORM", "fields.XxxField()"),
    PEEWEE("Peewee", "XxxField()"),
    SQLMODEL("SQLModel", "Field() + 类型注解"),
    DATACLASS("dataclass/attrs", "类型注解 + @dataclass"),
    UNKNOWN("未知", "未识别到已知 ORM 写法");

    private final String displayName;
    private final String hint;

    Dialect(String displayName, String hint) {
        this.displayName = displayName;
        this.hint = hint;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getHint() {
        return hint;
    }
}
