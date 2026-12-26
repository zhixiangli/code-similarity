# code-similarity

[![CI](https://github.com/zhixiangli/code-similarity/actions/workflows/ci.yml/badge.svg)](https://github.com/zhixiangli/code-similarity/actions/workflows/ci.yml)
[![License: Apache-2.0](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)
[![Java 11+](https://img.shields.io/badge/java-11%2B-orange)](#环境要求)
[![Maven Central](https://img.shields.io/maven-central/v/com.zhixiangli/code-similarity)](https://central.sonatype.com/artifact/com.zhixiangli/code-similarity)

[English](README.md) | 中文

`code-similarity` 是一个采用 Apache-2.0 协议、零运行时依赖的 Java 成对代码相似度检测库，核心仅 **262 行有效代码**（`src/main/java` 共 5 个类、446 行）。仓库内置易读的最长公共子序列（LCS）和余弦相似度实现、保留字符串/字符字面量的单遍状态机 C 风格注释移除器以及函数式 `SimilarityAlgorithm` 接口，编译目标为 Java 11 字节码。

> **范围说明：** `master` 当前提供成对代码的 Java API（LCS 与余弦相似度）。标识符归一化 Winnowing 指纹、批量 CLI 与 HTML 差异报告属于后续计划，目前尚未实现。

## 示例对照

下表分别使用 `new CodeSimilarity()`（LCS）和 `new CodeSimilarity(new CosineSimilarity())`，将代码 B 与基线字符串比对：

```java
String base = "int sum(int a, int b) { int total = a + b; return total; }";
```

| 场景 | 代码 B | LCS | Cosine | 原因 |
| --- | --- | --- | --- | --- |
| 完全相同 | `int sum(int a, int b) { int total = a + b; return total; }` | `1.0` | `1.0` | 完全一致 |
| 修改注释 | `/* add */ int sum(int a, int b) { int total = a + b; return total; } // sum` | `1.0` | `1.0` | 已移除 C 风格注释 |
| 调整格式 | <code>int sum(int a, int b) {<br>&nbsp;&nbsp;&nbsp;&nbsp;int total=a+b;<br>&nbsp;&nbsp;&nbsp;&nbsp;return total;<br>}</code> | `1.0` | `1.0` | 已忽略空白字符 |
| 重命名变量 | `int sum(int x, int y) { int result = x + y; return result; }` | `0.7111111111111111` | `0.6` | 标识符按原样匹配 |

在重命名变量一行中，去空白后两段长度分别为 44 与 46，LCS 保留 32 个匹配字符（`2 * 32 / (44 + 46)`）；余弦相似度保留共享的关键字与方法名（`int` 四次、`sum`、`return`），在平方范数 30 中占 18（`18 / 30`）。

## LCS 与余弦相似度对比

两种内置策略均返回 `[0.0, 1.0]` 范围内的相似度分值（`1.0` 表示预处理后一致，`0.0` 表示无重叠或输入为空）：

| 维度 | `LongestCommonSubsequenceSimilarity`（默认） | `CosineSimilarity` |
| --- | --- | --- |
| 输入表示 | 去空白后的 UTF-16 `char` 序列（`CodeUtils.removeBlank`） | `[a-zA-Z0-9$_]+` 词元频次袋（忽略标点与运算符） |
| 计算公式 | `2.0 * LCS(a, b) / (m + n)` | `dot(a, b) / (Math.sqrt(normA) * Math.sqrt(normB))`，截断至 `[0.0, 1.0]` |
| 顺序敏感 | 是（调整代码块顺序会降低分值） | 否（无序词频映射） |
| 时间复杂度 | 最坏 `O(m * n)`（先裁剪公共前后缀） | `O(len(a) + len(b))` |
| 额外空间 | `O(min(m, n))` 单行滚动 DP（含去空白字符串为 `O(m + n)`） | `O(len(a) + len(b))`（词元列表 + `HashMap` 计数） |
| 返回 `0.0` 条件 | `null`、空字符串或仅含空白/注释 | `null`、空字符串、仅含注释或无 `[a-zA-Z0-9$_]+` 词元 |

## 环境要求

- **运行时（`master`，`0.1.0`）：** Java 11+（`options.release = 11`，类文件主版本号 `55`，零运行时依赖）。
- **源码构建（`master`）：** JDK 17+（CI 使用内置 Gradle 9.4.0 `./gradlew` 在 JDK 17 与 21 上验证；仅测试依赖 JUnit 4）。

## 快速开始

```bash
git clone https://github.com/zhixiangli/code-similarity.git
cd code-similarity
./gradlew check assemble            # 生成 build/libs/code-similarity-0.1.0{,-sources,-javadoc}.jar
./gradlew publishToMavenLocal       # 可选：安装 com.zhixiangli:code-similarity:0.1.0 到 ~/.m2
```

Java 调用示例（`javac -cp build/libs/code-similarity-0.1.0.jar Example.java && java -cp .:build/libs/code-similarity-0.1.0.jar Example`，Windows 将 `:` 换为 `;`）：

```java
import com.zhixiangli.code.similarity.CodeSimilarity;
import com.zhixiangli.code.similarity.strategy.CosineSimilarity;

public class Example {
    public static void main(String[] args) {
        String a = "public static void main(String[] args) {System.out.println(1);}";
        String b = "public static void main(String[] args) {System.out.println(2);}";

        System.out.println(new CodeSimilarity().get(a, b));                        // 0.9827586206896551 (LCS)
        System.out.println(new CodeSimilarity(new CosineSimilarity()).get(a, b));  // 0.8999999999999998 (IEEE-754 下的 9 / 10)
    }
}
```

`CosineSimilarity` 使用 `double` 对 `long` 频次累加并按 `dot / (Math.sqrt(normA) * Math.sqrt(normB))` 防止溢出；对于 `9 / 10`，IEEE-754 下 `Math.sqrt(10.0) * Math.sqrt(10.0)` 等于 `10.000000000000002`，因此输出 `0.8999999999999998`。

接入自定义 `SimilarityAlgorithm`（`double get(String a, String b)`，传入 `null` 抛出 `NullPointerException`）：

```java
CodeSimilarity exactAfterComments = new CodeSimilarity((a, b) -> a.equals(b) ? 1.0 : 0.0);
```

## 架构与 API

1. **`CodeSimilarity`：** 任一输入为 `null` 或空串时返回 `0.0`，否则通过 `CodeUtils.removeComments` 移除 C 风格注释后委托给 `SimilarityAlgorithm`。
2. **`CodeUtils`：** 单遍状态机（`removeComments`、`removeBlockComments`、`removeSingleLineComments`、`removeBlank`），保留带转义的字符串（`"..."`）和字符（`'...'`）字面量，非嵌套 `/* ... */` 替换为单个空格 `' '`（使 `int/*c*/x` 保持 `int x`），保留 `//` 末尾的 `\r`/`\n`，并在 `removeBlank` 中保留增补 Unicode 码点。
3. **`SimilarityAlgorithm` 实现：** `LongestCommonSubsequenceSimilarity` 与 `CosineSimilarity`。

## Maven Central 旧版说明（`0.0.2`）

[Maven Central 上的 `com.zhixiangli:code-similarity:0.0.2`](https://central.sonatype.com/artifact/com.zhixiangli/code-similarity) 为 `2017-01-14` 发布的旧版 Java 8 构件，依赖 `commons-lang3:3.5` 与 `commons-collections4:4.1`，不包含 `master` 的零依赖 Java 11 重写与修复。建议直接从 `master` 构建 `0.1.0`。由于 `zhixiangli.com` 域名已不再持有，发布到 Maven Central 为可选项；未来如发布新版将迁移至 Maven Central Portal 的 `io.github.zhixiangli`。

## 局限

- **暂不支持 AST 或标识符归一化：** 重命名变量或改写控制流会拉低 LCS 与余弦相似度分值。
- **仅提供成对字符串 API：** 暂不含目录扫描、批量 CLI 或 HTML 报告。
- **仅移除 C 风格注释：** `CodeUtils.removeComments` 仅处理 `//` 与 `/* ... */`，不处理 Python（`#`）、SQL（`--`）或 HTML（`<!-- -->`）注释。
- **LCS 最坏时间仍为 `O(m * n)`：** 单行滚动 DP 将缓冲控制在 `O(min(m, n))`，但差异遍布全文的大文件仍需平方级时间。

## 相关链接与许可证

- 相关零依赖 Java 算法仓库：[zhixiangli/keyword-search](https://github.com/zhixiangli/keyword-search)
- [贡献指南](CONTRIBUTING.md) · [Maven Central 旧版页面](https://central.sonatype.com/artifact/com.zhixiangli/code-similarity) · [Apache-2.0 协议](LICENSE) · [作者更多项目 @zhixiangli](https://github.com/zhixiangli)
