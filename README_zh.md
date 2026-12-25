# code-similarity

[![CI](https://github.com/zhixiangli/code-similarity/actions/workflows/ci.yml/badge.svg)](https://github.com/zhixiangli/code-similarity/actions/workflows/ci.yml)
[![License: Apache-2.0](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)
[![Java 11+](https://img.shields.io/badge/java-11%2B-orange)](#环境要求)
[![Maven Central](https://img.shields.io/maven-central/v/com.zhixiangli/code-similarity)](https://central.sonatype.com/artifact/com.zhixiangli/code-similarity)

[English](README.md) | 中文

`code-similarity` 是一个采用 Apache-2.0 协议、零运行时依赖的 Java 代码相似度检测（代码查重）库，提供清晰易读的最长公共子序列（LCS）和余弦相似度（Cosine Similarity）实现。

它既适合作为学习基础代码查重原理的教学参考（例如数据结构课程作业或考试代码比对），也适合作为轻量、可扩展的库嵌入 JVM 项目。`master` 分支编译目标为 Java 11 字节码，不包含任何运行时第三方依赖，并在计算相似度前移除 C 风格注释。

> **范围说明：** `code-similarity` 当前仅提供成对代码的 LCS 与余弦相似度 Java API。基于标识符归一化的 **Winnowing** 指纹算法、**CLI 命令行工具** 以及 **HTML 对比报告** 属于后续计划，目前尚未实现。

## 环境要求

- **运行时（`master`）：** Java 11+（使用 `options.release = 11` 编译，类文件主版本号 55；零运行时依赖）。
- **源码构建（`master`）：** JDK 17 或 21（任何受仓库自带 Gradle 9.4.0 包装器 `./gradlew` 支持的 JDK 17+ 版本）。CI 在 JDK 17 和 JDK 21 上执行构建与测试（仅测试依赖 JUnit 4）。
- **Maven Central 旧版（`0.0.2`）：** Java 8+（见[安装与依赖](#安装与依赖)）。

## 快速开始

克隆仓库并从 `master` 构建 JAR：

```bash
git clone https://github.com/zhixiangli/code-similarity.git
cd code-similarity
./gradlew check jar
```

构建完成后会生成 `build/libs/code-similarity-0.0.2.jar`（Windows 请使用 `gradlew.bat`）。

将以下示例保存为 `Example.java`：

```java
import com.zhixiangli.code.similarity.CodeSimilarity;
import com.zhixiangli.code.similarity.strategy.CosineSimilarity;

public class Example {
    public static void main(String[] args) {
        String a = "public static void main(String[] args) {System.out.println(1);}";
        String b = "public static void main(String[] args) {System.out.println(2);}";

        // Default algorithm: Longest Common Subsequence (LCS).
        CodeSimilarity lcsSimilarity = new CodeSimilarity();
        System.out.println(lcsSimilarity.get(a, b)); // 0.9827586206896551

        // Switch to Cosine Similarity.
        CodeSimilarity cosineSimilarity = new CodeSimilarity(new CosineSimilarity());
        System.out.println(cosineSimilarity.get(a, b)); // 0.8999999999999998
    }
}
```

使用构建好的 JAR 编译并运行（Windows 请将 `:` 替换为 `;`）：

```bash
javac -cp build/libs/code-similarity-0.0.2.jar Example.java
java -cp .:build/libs/code-similarity-0.0.2.jar Example
```

预期输出：

```text
0.9827586206896551
0.8999999999999998
```

在上面的余弦相似度示例中，两段代码各包含 10 个频次为 1 的不同词元，其中 9 个相同（`9 / 10`）。为避免中间结果上溢或下溢，`CosineSimilarity` 按 `9.0 / (Math.sqrt(10.0) * Math.sqrt(10.0))` 计算；在 IEEE-754 `double` 精度下 `Math.sqrt(10.0) * Math.sqrt(10.0)` 为 `10.000000000000002`，因此输出 `0.8999999999999998`。

## 安装与依赖

### 方式一：从 `master` 源码构建（推荐）

`master` 包含零运行时依赖的 Java 11 构建，以及注释移除、LCS 滚动数组内存优化和余弦相似度修复。可使用 `./gradlew jar` 生成本地 JAR，或安装到本地 Maven 仓库（`~/.m2/repository`）：

```bash
./gradlew publishToMavenLocal
```

随后即可通过 `mavenLocal()` 引用 `com.zhixiangli:code-similarity:0.0.2`。

### 方式二：Maven Central 旧版构件（`0.0.2`）

当前发布在 [Maven Central](https://central.sonatype.com/artifact/com.zhixiangli/code-similarity) 上的 `com.zhixiangli:code-similarity:0.0.2` 是 **2017-01-14 发布的旧版 Java 8 构件**（类文件主版本号 52）。它依赖 `org.apache.commons:commons-lang3:3.5` 和 `org.apache.commons:commons-collections4:4.1`，**不包含** `master` 上的零依赖清理、Java 11 字节码目标以及各项问题修复。

Gradle（仅限旧版 `0.0.2`）：

```groovy
implementation 'com.zhixiangli:code-similarity:0.0.2'
```

Maven（仅限旧版 `0.0.2`）：

```xml
<dependency>
    <groupId>com.zhixiangli</groupId>
    <artifactId>code-similarity</artifactId>
    <version>0.0.2</version>
</dependency>
```

### Maven Central 命名空间说明

`build.gradle` 当前保留 `group = 'com.zhixiangli'` 和 `version = '0.0.2'`，以避免静默破坏既有坐标。由于 `zhixiangli.com` 域名已不再持有，发布到 Maven Central 属于可选项；如果未来选择发布新版本到 Maven Central，将迁移至 Maven Central Portal 下的 `io.github.zhixiangli` 命名空间（替代已下线的 `oss.sonatype.org`）。

## 算法原理

### 1. 预处理（`CodeSimilarity` 与 `CodeUtils`）

调用 `CodeSimilarity.get(a, b)` 时，若任一输入为 `null` 或空字符串，直接返回 `0.0`。否则先通过 `CodeUtils.removeComments` 移除 C 风格注释，再交给当前配置的 `SimilarityAlgorithm` 计算。

`CodeUtils.removeComments` 采用单遍状态机实现：

- 保留字符串字面量（`"..."`）与字符字面量（`'...'`）及其反斜杠转义（因此 `"https://example.com"` 不会被误删）；
- 将块注释（`/* ... */`）视为非嵌套（因此 `/*/` 不会提前闭合）；
- 将每个 `/* ... */` 块注释替换为单个空格 `' '`，避免相邻词元粘连（例如 `int/*c*/x` 变为 `int x`）；
- 移除 `//` 单行注释，同时保留其末尾的 `\r` 或 `\n` 换行符。

`CodeUtils.removeBlank` 移除 Unicode 空白字符，并通过 `Character::toString` 保留增补 Unicode 码点。如果直接调用 `CodeUtils.removeComments`，请注意输出中会保留上述空格与换行分隔符。

### 2. LCS 与余弦相似度对比

两种内置算法均返回 `[0.0, 1.0]` 范围内的分值：`1.0` 表示预处理后的输入一致，`0.0` 表示无重叠（或预处理后为空/无有效词元）。

| 维度 | `LongestCommonSubsequenceSimilarity`（默认） | `CosineSimilarity` |
| --- | --- | --- |
| 输入表示 | 去除空白后的字符序列（`CodeUtils.removeBlank`） | `[a-zA-Z0-9$_]+` 词元频次袋（忽略标点与运算符） |
| 计算公式 | `2.0 * LCS(a, b) / (m + n)`（`m`、`n` 为去空白后的长度） | `dot(a, b) / (Math.sqrt(normA) * Math.sqrt(normB))`，截断至 `[0.0, 1.0]` |
| 是否对顺序敏感 | 是（调整代码块顺序会降低分值） | 否（将词元视为无序频次映射） |
| 时间复杂度 | 最坏 `O(m * n)`（裁剪公共前后缀后仅在中间差异段执行） | `O(len(a) + len(b))`（顺序分词与 `HashMap` 计数） |
| 额外空间 | 单行滚动数组 DP 缓冲区为 `O(min(m, n))`（计入 `CodeUtils.removeBlank` 返回的两份去空白字符串后总计 `O(m + n)`） | `O(len(a) + len(b))`（将所有匹配的词元子串含重复项存入列表，外加频次映射） |
| 返回 `0.0` 的条件 | `null`、空字符串或仅含空白/注释 | `null`、空字符串、仅含注释或不含 `[a-zA-Z0-9$_]+` 词元 |

由于两种算法均直接基于原始文本与标识符，不解析抽象语法树（AST），**重命名变量或函数会降低两者的相似度分值**。此外，`LongestCommonSubsequenceSimilarity` 在去除空白后基于 UTF-16 `char` 执行 DP；`CosineSimilarity` 使用 `double` 对 `long` 频次累加，避免 32 位整型溢出。

### 3. 自定义算法

`CodeSimilarity` 可在构造函数或 `setSimilarityAlgorithm(...)` 中接收任意 `SimilarityAlgorithm`（`double get(String a, String b)`）实现。两者均会拒绝 `null` 并抛出 `NullPointerException`。

```java
import com.zhixiangli.code.similarity.CodeSimilarity;

CodeSimilarity exactAfterComments = new CodeSimilarity((a, b) -> a.equals(b) ? 1.0 : 0.0);
```

### 公开 API 概览

- `com.zhixiangli.code.similarity.CodeSimilarity`：入口类，负责移除注释并委托给 `SimilarityAlgorithm`（默认 `LongestCommonSubsequenceSimilarity`）。
- `com.zhixiangli.code.similarity.SimilarityAlgorithm`：函数式接口，定义 `double get(String a, String b)`。
- `com.zhixiangli.code.similarity.strategy.LongestCommonSubsequenceSimilarity`：基于前后缀裁剪与滚动行 DP 的归一化 LCS 相似度。
- `com.zhixiangli.code.similarity.strategy.CosineSimilarity`：基于 `[a-zA-Z0-9$_]+` 词频的余弦相似度。
- `com.zhixiangli.code.similarity.common.CodeUtils`：提供 `removeComments`、`removeBlockComments`、`removeSingleLineComments` 与 `removeBlank`。

## 后续计划

以下功能计划在后续版本中实现，**目前尚未包含在仓库中**：

- 面向 Java 及 C 系语言的标识符归一化分词与 **Winnowing**（MOSS 风格）指纹算法。
- 批量成对比对的 **CLI** 工具与单文件 **HTML 差异报告**。

## 与同类工具对比

截至 2026 年 12 月：

| 工具 | 许可证 | 语言 / 运行时 | 依赖 | 核心能力 | 最新发布 |
| --- | --- | --- | --- | --- | --- |
| `code-similarity`（`master`） | Apache-2.0 | Java（11+ 字节码；构建需 JDK 17+） | 无运行时依赖 | 易读的成对 LCS 与余弦相似度 Java 库（教学 + 嵌入） | `master` 尚未发版（旧版 `0.0.2`：2017-01） |
| [jplag/JPlag](https://github.com/jplag/JPlag) | GPL-3.0 | Java（SE 25） | 语言解析器（JavaC、ANTLR 4、JavaCC 等） | 基于解析器的抄袭检测（19 种格式 + 多语言）、CLI、Java API、报告查看 UI、可选词元归一化 | `v6.3.0`（2025-12） |
| [kucherenko/jscpd](https://github.com/kucherenko/jscpd) | MIT | Rust 原生二进制（v5） | 独立二进制（无运行时依赖；源码构建含 Rust crate 依赖） | 基于 Rabin-Karp 哈希的 220+ 格式复制粘贴与克隆检测；可选 Type-2/Type-3 通道 | `v5.4.4`（2026-12） |
| [PMD CPD](https://pmd.github.io/pmd/pmd_userdocs_cpd.html)（[pmd/pmd](https://github.com/pmd/pmd)） | BSD-style | Java（8+ 运行；构建需 JDK 21+） | PMD 发行包 / 语言模块 JAR | 通过 CLI、Ant 任务与 Maven 插件进行多语言复制粘贴检测 | `7.30.0`（2026-11） |

## 适用边界（何时不建议使用）

- **严肃的学术抄袭判定或抗混淆场景：** 两种算法均不构建 AST，也不做标识符归一化，重命名变量或改写控制流会拉低分值。此类场景请使用 JPlag 等基于解析器的工具。
- **整个代码仓库的重复代码扫描：** `code-similarity` 每次仅比较两个 `String` 输入，目前没有目录扫描、CLI 或 HTML 报告。请使用 PMD CPD 或 jscpd。
- **非 C 风格注释语言：** `CodeUtils.removeComments` 仅移除 `//` 与 `/* ... */`。处理 Python（`#`）、SQL（`--`）或 HTML（`<!-- -->`）等语言前需要自行预处理注释。
- **对延迟敏感的超长文件 LCS 比对：** `LongestCommonSubsequenceSimilarity` 虽然将 DP 缓冲区控制在 `O(min(m, n))`（计入去空白字符串后为 `O(m + n)`），但当两段代码整体差异较大时，最坏时间复杂度仍为 `O(m * n)`。
- **当前必须直接从 Maven Central 引入最新版：** 目前 Maven Central 上仅有 2017 年发布的旧版 Java 8 构件（`0.0.2`，含 Apache Commons 依赖）。如需零依赖 Java 11 版本，请从 `master` 构建。

## 常见问题（FAQ）

### 为什么快速开始中的余弦相似度输出 `0.8999999999999998` 而不是 `0.9`？

两段示例各有 10 个频次为 1 的不同词元，其中 9 个相同，精确值为 `9 / 10`。`CosineSimilarity` 采用 `9.0 / (Math.sqrt(10.0) * Math.sqrt(10.0))` 防止中间结果上溢或下溢；在 IEEE-754 `double` 中 `Math.sqrt(10.0) * Math.sqrt(10.0)` 等于 `10.000000000000002`，因此结果为 `0.8999999999999998`。

### `CosineSimilarity` 返回的是余弦相似度还是余弦距离？

它返回 `[0.0, 1.0]` 范围内的**余弦相似度**：`1.0` 表示词频方向完全一致，`0.0` 表示没有共同词元（余弦距离应为 `1.0 - similarity`）。早期版本 README 曾将其误写为 "Cosine Distance"。

### 应该使用 Maven Central 的 `0.0.2` 还是从 `master` 构建？

如需零运行时依赖、Java 11 字节码以及注释移除、LCS 滚动数组内存和余弦相似度修复，请从 `master` 构建。`com.zhixiangli:code-similarity:0.0.2` 是 `2017-01-14` 发布的旧版 Java 8 构件，依赖 `commons-lang3:3.5` 和 `commons-collections4:4.1`。如未来选择向 Maven Central 发布新版本，将使用 `io.github.zhixiangli` 命名空间。

### `code-similarity` 能识别变量重命名或代码格式调整吗？

它可以忽略空白字符变化和 C 风格注释（`//`、`/* ... */`），且 `CosineSimilarity` 不受代码块重排影响。但由于标识符按原样匹配，重命名变量或函数会降低 LCS 和余弦相似度分值。标识符归一化与 Winnowing 属于后续计划。

### `CodeUtils.removeComments` 如何处理字符串字面量和相邻词元？

它通过单遍状态机扫描输入，保留字符串和字符字面量中的 `//` 与 `/*`（支持反斜杠转义）。块注释不支持嵌套，会被替换为单个空格 `' '`，因此 `int/*c*/x` 会变为 `int x` 而不是 `intx`。单行 `//` 注释会保留末尾的 `\r` 或 `\n` 换行符。

### 什么情况下 `code-similarity` 比 JPlag 更合适？

如果你需要一个小巧、易读、Apache-2.0 协议、零运行时依赖且兼容 Java 11+ 的库，用于教学、原型验证或在 JVM 应用中做轻量成对评分（且不希望引入 GPL-3.0 协议或 Java SE 25 运行时），可以选择 `code-similarity`。如果你需要多语言、基于解析器的抄袭检测和交互式报告查看器，请选择 JPlag。

## 参与贡献与相关链接

- 欢迎提交贡献，请参阅 [CONTRIBUTING.md](CONTRIBUTING.md)。
- 相关 Java 算法仓库：[zhixiangli/keyword-search](https://github.com/zhixiangli/keyword-search)
- Maven Central 旧版页面：[com.zhixiangli:code-similarity](https://central.sonatype.com/artifact/com.zhixiangli/code-similarity)
- 更多项目：[github.com/zhixiangli](https://github.com/zhixiangli)

## 许可证

本项目基于 Apache License, Version 2.0（`Apache-2.0`）发布，详见 [LICENSE](LICENSE)。
