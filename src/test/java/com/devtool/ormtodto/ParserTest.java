package com.devtool.ormtodto;

import com.devtool.ormtodto.model.Dialect;
import com.devtool.ormtodto.model.ModelField;
import com.devtool.ormtodto.model.ModelInfo;
import com.devtool.ormtodto.parser.ParserRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ParserTest {

    private static ModelField field(ModelInfo m, String name) {
        for (ModelField f : m.fields) if (f.name.equals(name)) return f;
        return null;
    }

    @Test
    void sqlalchemy2_shouldParseTypedModel() {
        String code = """
                class User(Base):
                    __tablename__ = "users"
                    id: Mapped[int] = mapped_column(Integer, primary_key=True, comment="用户id")
                    username: Mapped[str] = mapped_column(String(15), comment="用户名")
                    email: Mapped[Optional[str]] = mapped_column(String(50), comment="邮箱")
                    role: Mapped[Optional[UserRole]] = mapped_column(
                        Enum(UserRole, name="role"), default=UserRole.STUDENT,
                        comment="角色: student学生, admin管理员")
                    password: Mapped[str] = mapped_column(String(260), comment="密码")
                """;
        ModelInfo m = ParserRegistry.parse(code);
        assertNotNull(m);
        assertEquals("User", m.className);
        assertEquals(Dialect.SQLALCHEMY_2, m.dialect);
        assertEquals(5, m.fields.size());

        ModelField id = field(m, "id");
        assertNotNull(id);
        assertEquals("int", id.dtoType());
        assertEquals("用户id", id.comment);
        assertFalse(id.optional);

        ModelField email = field(m, "email");
        assertNotNull(email);
        assertTrue(email.optional);
        assertEquals("str", email.dtoType());

        ModelField role = field(m, "role");
        assertNotNull(role);
        assertTrue(role.hasDefault);
        assertTrue(role.optional);
        assertEquals("str", role.dtoType());
        assertEquals("角色: student学生, admin管理员", role.comment);

        ModelField password = field(m, "password");
        assertNotNull(password);
        assertFalse(password.included, "敏感字段默认排除");
    }

    @Test
    void sqlalchemy2_shouldHandleMultilineMappedColumn() {
        String code = """
                class Product(Base):
                    id: Mapped[int] = mapped_column(Integer, primary_key=True)
                    name: Mapped[str] = mapped_column(
                        String(100),
                        nullable=False,
                        comment="商品名称"
                    )
                """;
        ModelInfo m = ParserRegistry.parse(code);
        assertNotNull(m);
        assertEquals(2, m.fields.size());
        assertEquals("商品名称", field(m, "name").comment);
    }

    @Test
    void sqlalchemy1_shouldParseColumnStyle() {
        String code = """
                class User(Base):
                    __tablename__ = "user"
                    id = Column(Integer, primary_key=True, comment="主键")
                    name = Column(String(50), nullable=False, comment="姓名")
                    nickname = Column(String(30), nullable=True, default="anon")
                    age = Column(Integer)
                """;
        ModelInfo m = ParserRegistry.parse(code);
        assertNotNull(m);
        assertEquals(Dialect.SQLALCHEMY_1, m.dialect);
        assertEquals(4, m.fields.size());
        assertEquals("int", field(m, "id").dtoType());
        assertEquals("str", field(m, "name").dtoType());
        assertTrue(field(m, "nickname").optional);
        assertFalse(field(m, "name").optional);
    }

    @Test
    void django_shouldParseModelFields() {
        String code = """
                class Article(models.Model):
                    title = models.CharField(max_length=100, verbose_name="标题", help_text="文章标题")
                    body = models.TextField(null=True, blank=True)
                    view_count = models.IntegerField(default=0)
                    price = models.DecimalField(max_digits=10, decimal_places=2)
                    created_at = models.DateTimeField(auto_now_add=True)
                """;
        ModelInfo m = ParserRegistry.parse(code);
        assertNotNull(m);
        assertEquals(Dialect.DJANGO, m.dialect);
        assertEquals(5, m.fields.size());
        assertEquals("str", field(m, "title").dtoType());
        assertEquals("文章标题", field(m, "title").comment);
        assertEquals("str", field(m, "body").dtoType());
        assertTrue(field(m, "body").optional);
        assertEquals("int", field(m, "view_count").dtoType());
        assertEquals("Decimal", field(m, "price").dtoType());
        assertEquals("datetime", field(m, "created_at").dtoType());
    }

    @Test
    void tortoise_shouldParseModelFields() {
        String code = """
                class Event(Model):
                    id = fields.IntField(primary_key=True)
                    name = fields.TextField(description="事件名称")
                    datetime = fields.DatetimeField(null=True)
                    prize = fields.DecimalField(max_digits=10, decimal_places=2, null=True)
                """;
        ModelInfo m = ParserRegistry.parse(code);
        assertNotNull(m);
        assertEquals(Dialect.TORTOISE, m.dialect);
        assertEquals(4, m.fields.size());
        assertEquals("事件名称", field(m, "name").comment);
        assertEquals("datetime", field(m, "datetime").dtoType());
        assertTrue(field(m, "datetime").optional);
        assertEquals("Decimal", field(m, "prize").dtoType());
    }

    @Test
    void peewee_shouldParseBareFields() {
        String code = """
                class Tweet(BaseModel):
                    user = ForeignKeyField(User, backref="tweets")
                    content = TextField()
                    timestamp = DateTimeField(default=datetime.datetime.now)
                    is_published = BooleanField(default=True)
                """;
        ModelInfo m = ParserRegistry.parse(code);
        assertNotNull(m);
        assertEquals(Dialect.PEEWEE, m.dialect);
        assertEquals(4, m.fields.size());
        assertEquals("str", field(m, "content").dtoType());
        assertEquals("datetime", field(m, "timestamp").dtoType());
        assertEquals("bool", field(m, "is_published").dtoType());
    }

    @Test
    void sqlmodel_shouldParseFieldAndPlainAnnotations() {
        String code = """
                class Hero(SQLModel, table=True):
                    id: int | None = Field(default=None, primary_key=True)
                    name: str
                    secret_name: str
                    age: int | None = None
                """;
        ModelInfo m = ParserRegistry.parse(code);
        assertNotNull(m);
        assertEquals(Dialect.SQLMODEL, m.dialect);
        assertEquals(4, m.fields.size());
        assertEquals("int", field(m, "id").dtoType());
        assertTrue(field(m, "id").optional);
        assertEquals("str", field(m, "name").dtoType());
        assertTrue(field(m, "age").optional);
    }

    @Test
    void dataclass_shouldParsePlainAnnotations() {
        String code = """
                @dataclass
                class Config:
                    host: str = "localhost"
                    port: int = 8080
                    debug: bool = False
                    tags: Optional[str] = None
                """;
        ModelInfo m = ParserRegistry.parse(code);
        assertNotNull(m);
        assertEquals(Dialect.DATACLASS, m.dialect);
        assertEquals(4, m.fields.size());
        assertEquals("str", field(m, "host").dtoType());
        assertEquals("int", field(m, "port").dtoType());
        assertTrue(field(m, "tags").optional);
    }

    @Test
    void parseAtCaret_shouldPickNearestClass() {
        String code = """
                class First(Base):
                    a: Mapped[int] = mapped_column(Integer)

                class Second(Base):
                    b: Mapped[str] = mapped_column(String(10))
                    c: Mapped[int] = mapped_column(Integer)
                """;
        int caret = code.indexOf("class Second") + 20;
        ModelInfo m = ParserRegistry.parseAtCaret(code, caret);
        assertNotNull(m);
        assertEquals("Second", m.className);
        assertEquals(2, m.fields.size());
    }

    @Test
    void unknownCode_shouldReturnNull() {
        assertNull(ParserRegistry.parse("x = 1\ny = 2"));
    }
}
