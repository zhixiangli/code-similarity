# code-similarity

[![CI](https://github.com/zhixiangli/code-similarity/actions/workflows/ci.yml/badge.svg)](https://github.com/zhixiangli/code-similarity/actions/workflows/ci.yml)
[![License: Apache-2.0](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)
[![Java 11+](https://img.shields.io/badge/java-11%2B-orange)](#requirements)
[![Maven Central](https://img.shields.io/maven-central/v/com.zhixiangli/code-similarity)](https://central.sonatype.com/artifact/com.zhixiangli/code-similarity)

English | [中文](README_zh.md)

`code-similarity` is an Apache-2.0, zero-dependency Java library for pairwise source-code similarity in **262 SLOC** (446 lines across 5 classes in `src/main/java`). It ships readable Longest Common Subsequence (LCS) and cosine similarity implementations, a single-pass state-machine C-comment stripper that preserves string/character literals, and a functional `SimilarityAlgorithm` interface targeting Java 11 bytecode.

> **Scope:** `master` provides the pairwise Java API (LCS and cosine). Identifier-normalized Winnowing fingerprinting, a batch CLI, and an HTML diff report are planned follow-up work and are not implemented yet.

## Worked Examples

Each row compares Code B against this baseline using `new CodeSimilarity()` (LCS) and `new CodeSimilarity(new CosineSimilarity())`:

```java
String base = "int sum(int a, int b) { int total = a + b; return total; }";
```

| Case | Code B | LCS | Cosine | Reason |
| --- | --- | --- | --- | --- |
| Identical | `int sum(int a, int b) { int total = a + b; return total; }` | `1.0` | `1.0` | Exact match |
| Comment-edited | `/* add */ int sum(int a, int b) { int total = a + b; return total; } // sum` | `1.0` | `1.0` | C-style comments stripped |
| Reformatted | <code>int sum(int a, int b) {<br>&nbsp;&nbsp;&nbsp;&nbsp;int total=a+b;<br>&nbsp;&nbsp;&nbsp;&nbsp;return total;<br>}</code> | `1.0` | `1.0` | Whitespace ignored |
| Variable-renamed | `int sum(int x, int y) { int result = x + y; return result; }` | `0.7111111111111111` | `0.6` | Identifiers matched verbatim |

In the renamed row, LCS keeps 32 matching non-whitespace characters across lengths 44 and 46 (`2 * 32 / (44 + 46)`), and cosine keeps the shared keyword/method tokens (`int` four times, `sum`, `return`) over a squared norm of 30 (`18 / 30`).

## LCS vs. Cosine Comparison

Both built-in strategies return a similarity score in `[0.0, 1.0]` (`1.0` = identical after preprocessing, `0.0` = no overlap or empty input):

| Aspect | `LongestCommonSubsequenceSimilarity` (default) | `CosineSimilarity` |
| --- | --- | --- |
| Representation | Non-whitespace UTF-16 `char` sequence (`CodeUtils.removeBlank`) | Bag of `[a-zA-Z0-9$_]+` token counts (punctuation/operators ignored) |
| Formula | `2.0 * LCS(a, b) / (m + n)` | `dot(a, b) / (Math.sqrt(normA) * Math.sqrt(normB))`, clamped to `[0.0, 1.0]` |
| Order-sensitive | Yes (block reordering lowers score) | No (unordered token frequencies) |
| Time | `O(m * n)` worst case (trims common prefix/suffix first) | `O(len(a) + len(b))` |
| Extra space | `O(min(m, n))` rolling single-row DP (`O(m + n)` including stripped strings) | `O(len(a) + len(b))` (token lists + `HashMap` counts) |
| Returns `0.0` when | `null`, empty, or whitespace/comment-only | `null`, empty, comment-only, or no `[a-zA-Z0-9$_]+` tokens |

## Requirements

- **Runtime (`master`, `0.1.0`):** Java 11+ (`options.release = 11`, class file major version `55`, zero runtime dependencies).
- **Build (`master`):** JDK 17+ (tested in CI on JDK 17 and 21 via bundled Gradle 9.4.0 `./gradlew`; JUnit 4 for tests only).

## Quick Start

```bash
git clone https://github.com/zhixiangli/code-similarity.git
cd code-similarity
./gradlew check assemble            # Builds build/libs/code-similarity-0.1.0{,-sources,-javadoc}.jar
./gradlew publishToMavenLocal       # Optional: install com.zhixiangli:code-similarity:0.1.0 to ~/.m2
```

Use in Java (`javac -cp build/libs/code-similarity-0.1.0.jar Example.java && java -cp .:build/libs/code-similarity-0.1.0.jar Example`, replacing `:` with `;` on Windows):

```java
import com.zhixiangli.code.similarity.CodeSimilarity;
import com.zhixiangli.code.similarity.strategy.CosineSimilarity;

public class Example {
    public static void main(String[] args) {
        String a = "public static void main(String[] args) {System.out.println(1);}";
        String b = "public static void main(String[] args) {System.out.println(2);}";

        System.out.println(new CodeSimilarity().get(a, b));                        // 0.9827586206896551 (LCS)
        System.out.println(new CodeSimilarity(new CosineSimilarity()).get(a, b));  // 0.8999999999999998 (9 / 10 in IEEE-754)
    }
}
```

`CosineSimilarity` evaluates `dot / (Math.sqrt(normA) * Math.sqrt(normB))` with `double` accumulation over `long` counts to prevent overflow; for `9 / 10`, IEEE-754 `Math.sqrt(10.0) * Math.sqrt(10.0)` is `10.000000000000002`, yielding `0.8999999999999998`.

Plug in any custom `SimilarityAlgorithm` (`double get(String a, String b)`; `null` throws `NullPointerException`):

```java
CodeSimilarity exactAfterComments = new CodeSimilarity((a, b) -> a.equals(b) ? 1.0 : 0.0);
```

## Architecture and API

1. **`CodeSimilarity`:** returns `0.0` on `null`/empty inputs, strips C-style comments via `CodeUtils.removeComments`, and delegates to the configured `SimilarityAlgorithm`.
2. **`CodeUtils`:** single-pass state machine (`removeComments`, `removeBlockComments`, `removeSingleLineComments`, `removeBlank`) that preserves string (`"..."`) and char (`'...'`) literals with backslash escapes, treats `/* ... */` as non-nested and replaces each block comment with `' '` (so `int/*c*/x` stays `int x`), keeps `\r`/`\n` after `//` comments, and preserves supplementary Unicode code points in `removeBlank`.
3. **`SimilarityAlgorithm` implementations:** `LongestCommonSubsequenceSimilarity` and `CosineSimilarity`.

## Legacy Maven Central (`0.0.2`)

[Maven Central `com.zhixiangli:code-similarity:0.0.2`](https://central.sonatype.com/artifact/com.zhixiangli/code-similarity) is a legacy Java 8 build from `2017-01-14` that pulls in `commons-lang3:3.5` and `commons-collections4:4.1` and predates the zero-dependency Java 11 rewrite and bug fixes on `master`. Build `0.1.0` from `master` instead. Because `zhixiangli.com` is no longer held, publishing to Maven Central is optional; any future Maven Central release would move to `io.github.zhixiangli` on Maven Central Portal.

## Limitations

- **No AST or identifier normalization yet:** renaming variables or rewriting control flow lowers both LCS and cosine scores.
- **Pairwise string API only:** no directory traversal, batch CLI, or HTML report yet.
- **C-style comments only:** `CodeUtils.removeComments` strips `//` and `/* ... */`, not Python (`#`), SQL (`--`), or HTML (`<!-- -->`) comments.
- **Worst-case `O(m * n)` LCS runtime:** rolling-row DP keeps DP buffer memory at `O(min(m, n))`, but highly divergent large files still run in quadratic time.

## Links and License

- Related zero-dependency Java algorithm repo: [zhixiangli/keyword-search](https://github.com/zhixiangli/keyword-search)
- [Contributing](CONTRIBUTING.md) · [Legacy Maven Central](https://central.sonatype.com/artifact/com.zhixiangli/code-similarity) · [Apache-2.0 License](LICENSE) · [More projects by @zhixiangli](https://github.com/zhixiangli)
