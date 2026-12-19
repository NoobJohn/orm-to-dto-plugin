# ORM2DTO · Pydantic DTO 生成器

> 在 PyCharm 中把 ORM 模型类一键转换为 Pydantic v2 DTO 的插件。

选中模型类（或把光标放进类里）→ 右键 → **生成 Pydantic DTO**，字段类型、可选性、注释自动转换，弹窗里还能微调，生成结果可复制到剪贴板或直接写入目标目录。

## 特性

- **多 ORM 支持**：自动识别 6 类模型写法（见下表），无需手动选择框架
- **智能转换**：字段类型映射、`Optional` / `nullable` 识别、注释转 `Field(description=...)`
- **可视化微调**：字段表格支持勾选包含、切换 Optional、双击编辑注释；全选 / 全不选 / 反选一键操作
- **安全默认**：`password` / `secret` / `token` / `api_key` 等敏感字段默认排除
- **灵活输出**：复制到剪贴板，或保存到目标目录（默认就是当前模型文件所在目录，保存后自动打开）
- **可扩展架构**：策略模式 + 自动探测，新增 ORM 只需添加一个解析器类并注册
- **质量保障**：19 项单元测试覆盖解析、生成、校验全流程

## 界面预览

![生成 Pydantic DTO 对话框](p1.png)

## 支持的 ORM

| ORM / 写法 | 字段定义示例 | 识别状态 |
|---|---|---|
| SQLAlchemy 2.0 | `id: Mapped[int] = mapped_column(primary_key=True)` | ✅ |
| SQLAlchemy 1.x | `id = Column(Integer, primary_key=True)` | ✅ |
| Django ORM | `name = models.CharField(max_length=50)` | ✅ |
| Tortoise ORM | `name = fields.CharField(max_length=50)` | ✅ |
| Peewee | `name = CharField()` | ✅ |
| SQLModel | `name: str` / `id: int \| None = Field(default=None)` | ✅ |
| dataclass / attrs / Pydantic | `name: str = "默认值"` | ✅ |

> 注释来源：`mapped_column(comment=...)` / `Column(comment=...)` 的 `comment`、`help_text` / `verbose_name`（Django）、`description`（Tortoise）等，均会被提取为 `Field(description=...)`。

## 转换效果

源模型（SQLAlchemy 2.0）：

```python
class User(Base):
    id: Mapped[int] = mapped_column(Integer, primary_key=True, comment="用户id")
    username: Mapped[str] = mapped_column(String(15), comment="用户名")
    email: Mapped[Optional[str]] = mapped_column(String(50), comment="邮箱")
    password: Mapped[str] = mapped_column(String(260), comment="密码")
```

生成的 DTO：

```python
from pydantic import BaseModel, ConfigDict, Field


class UserResponseDto(BaseModel):
    id: int
    username: str = Field(description="用户名")
    email: str | None = Field(default=None, description="邮箱")

    model_config = ConfigDict(from_attributes=True)
```

（`password` 作为敏感字段默认排除，可在弹窗里重新勾选。）

## 安装

### 方式一：从磁盘安装（推荐）

1. 打开 PyCharm 设置 → 插件（Plugins）→ 右上角齿轮 → 从磁盘安装插件（Install Plugin from Disk...）
2. 选择 `orm-to-dto-plugin-1.1.0.zip`
3. 点击 **OK**，按提示重启 IDE

### 方式二：手动放置

把插件目录解压到 PyCharm 配置目录的 `plugins/` 下，重启 IDE：

```
%APPDATA%\JetBrains\PyCharm2026.3\plugins\orm-to-dto-plugin\
```

验证：设置 → 插件 → 已安装（Installed）里能看到 **ORM2DTO · Pydantic DTO 生成器** 且已勾选。

## 使用

1. 打开一个包含 ORM 模型的 Python 文件
2. 选中模型类的代码（或把光标放进类内部）
3. 右键 → **生成 Pydantic DTO**
4. 在弹窗中调整：
   - DTO 类名（默认 `原类名 + ResponseDto`）
   - 字段的包含 / Optional / 注释（双击表格单元格编辑）
   - 全选 / 全不选 / 反选
   - 输出方式：剪贴板 或 目标目录
5. 点击 **生成**

## 项目结构

```
src/main/java/com/devtool/ormtodto/
├── model/          # 统一中间表示（ModelInfo / ModelField / Dialect）
├── parser/         # 解析器策略层
│   ├── OrmParser.java          # 策略接口（核心扩展点）
│   ├── AbstractOrmParser.java  # 公共工具（类体提取、多行合并、参数解析）
│   ├── ParserRegistry.java     # 注册表 + 自动探测调度
│   └── *Parser.java            # 各 ORM 的具体解析器
├── generator/      # DTO 生成层（DtoGenerator / TypeMapper / GenOptions）
├── validation/     # 约束校验（Validators）
├── DtoDialog.java          # 设置对话框
├── GenerateDtoAction.java  # 右键入口
└── ModelParser.java        # 兼容门面
```

数据流：

```
Python 源码 → 类体提取 → 各解析器探测打分 → 最优解析器 → ModelInfo(IR)
           → 用户微调 → DtoGenerator → Pydantic DTO → 剪贴板 / 文件
```

## 如何新增一个 ORM 支持

架构的核心扩展点只有两处，新增框架无需改动生成器或 UI：

1. 新建解析器：继承 `AbstractOrmParser`，实现 `OrmParser` 的 `dialect()` / `detect()` / `parse()` 三个方法
2. 注册：在 `ParserRegistry.PARSERS` 列表里加入一个实例
3. 若是新方言，在 `Dialect` 枚举加一个值；若有新字段类型，在 `TypeMapper` 的映射表补一条
4. 在 `src/test/java` 下加一个解析测试用例

## 构建与测试

环境依赖：JDK 21+（PyCharm 自带 JBR 25 可用）。项目自带 Gradle Wrapper，无需单独安装 Gradle。

```bash
# 运行单元测试
./gradlew test

# 构建可分发插件 zip
./gradlew buildPlugin
```

产物：`build/distributions/orm-to-dto-plugin-1.1.0.zip`

## 签名与发布

插件市场要求签名。签名密钥不入库，通过环境变量提供：

```bash
export CERTIFICATE_CHAIN="证书链内容"
export PRIVATE_KEY="私钥内容"
export PRIVATE_KEY_PASSWORD="私钥密码"
./gradlew signPlugin        # 生成签名包 *-signed.zip
```

证书可用 OpenSSL 自签（`openssl genpkey` + `openssl req -x509`），或在插件市场后台生成。

后续版本自动发布：在打 `v*` tag 时，GitHub Actions 会自动构建、签名并发布到插件市场。需先在仓库配置四个 Secret：`CERTIFICATE_CHAIN`、`PRIVATE_KEY`、`PRIVATE_KEY_PASSWORD`、`PUBLISH_TOKEN`。本地手动发布：

```bash
export PUBLISH_TOKEN="市场后台生成的永久令牌"
./gradlew publishPlugin
```

## 目标 IDE

- PyCharm 2026.3（build `PY-263.8311.194`）
- `since-build 263` / `until-build 263.*`
- 依赖 `com.intellij.modules.python`

## 许可证

本项目采用 [MIT 许可证](LICENSE)，可自由使用、修改与分发。
