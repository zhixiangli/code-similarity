# code-similarity

[![CI](https://github.com/zhixiangli/code-similarity/actions/workflows/ci.yml/badge.svg)](https://github.com/zhixiangli/code-similarity/actions/workflows/ci.yml)
[![License: Apache-2.0](https://img.shields.io/badge/license-Apache--2.0-blue)](LICENSE)
[![Java 11+](https://img.shields.io/badge/java-11%2B-orange)](#requirements)
[![Maven Central](https://img.shields.io/maven-central/v/com.zhixiangli/code-similarity)](https://central.sonatype.com/artifact/com.zhixiangli/code-similarity)

English | [中文](README_zh.md)

`code-similarity` is an Apache-2.0, zero-dependency Java library that computes source code similarity using readable Longest Common Subsequence (LCS) and cosine similarity implementations.

It works both as an educational reference for how basic code similarity detection operates (such as coursework or exam checks) and as a lightweight, extensible library for JVM projects. On `master`, it targets Java 11 bytecode with zero runtime dependencies and strips C-style comments before scoring.

> **Scope note:** `code-similarity` currently exposes only the Java API for pairwise LCS and cosine similarity. Identifier-normalized **Winnowing** fingerprinting, a **CLI**, and an **HTML report** are planned follow-up work and are not implemented yet.

## Requirements

- **Runtime (`master`):** Java 11+ (compiled with `options.release = 11`, class file major version 55; zero runtime dependencies).
- **Building from source (`master`):** JDK 17 or 21 (any JDK supported by the bundled Gradle 9.4.0 wrapper `./gradlew`, JDK 17+). CI verifies builds and tests on JDK 17 and JDK 21 (using JUnit 4 for tests only).
- **Legacy Maven Central (`0.0.2`):** Java 8+ (see [Installation](#installation)).

## Quick Start

Clone the repository and build the JAR from `master`:

```bash
git clone https://github.com/zhixiangli/code-similarity.git
cd code-similarity
./gradlew check jar
```

This creates `build/libs/code-similarity-0.0.2.jar` (on Windows, use `gradlew.bat`).

Save the following example as `Example.java`:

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

Compile and run against the built JAR (replace `:` with `;` on Windows):

```bash
javac -cp build/libs/code-similarity-0.0.2.jar Example.java
java -cp .:build/libs/code-similarity-0.0.2.jar Example
```

Expected output:

```text
0.9827586206896551
0.8999999999999998
```

For cosine similarity above, the two inputs each contain 10 distinct frequency-1 tokens with 9 in common (`9 / 10`). `CosineSimilarity` evaluates `9.0 / (Math.sqrt(10.0) * Math.sqrt(10.0))` to avoid intermediate overflow or underflow, which yields `0.8999999999999998` in IEEE-754 `double` because `Math.sqrt(10.0) * Math.sqrt(10.0)` is `10.000000000000002`.

## Installation

### Option 1: Build from `master` (recommended)

`master` contains the zero-dependency Java 11 build along with the comment-stripping, LCS rolling-memory, and cosine fixes. Build a local JAR with `./gradlew jar`, or install it into your local Maven repository (`~/.m2/repository`):

```bash
./gradlew publishToMavenLocal
```

You can then reference `com.zhixiangli:code-similarity:0.0.2` from `mavenLocal()`.

### Option 2: Legacy Maven Central artifact (`0.0.2`)

The published [Maven Central artifact](https://central.sonatype.com/artifact/com.zhixiangli/code-similarity) `com.zhixiangli:code-similarity:0.0.2` is a **legacy Java 8 release** published on `2017-01-14` (class file major version 52). It pulls in `org.apache.commons:commons-lang3:3.5` and `org.apache.commons:commons-collections4:4.1`, and it does **not** include the zero-dependency cleanup, Java 11 target, or bug fixes on `master`.

Gradle (legacy `0.0.2` only):

```groovy
implementation 'com.zhixiangli:code-similarity:0.0.2'
```

Maven (legacy `0.0.2` only):

```xml
<dependency>
    <groupId>com.zhixiangli</groupId>
    <artifactId>code-similarity</artifactId>
    <version>0.0.2</version>
</dependency>
```

### Maven Central namespace note

`build.gradle` currently keeps `group = 'com.zhixiangli'` and `version = '0.0.2'` so existing coordinates do not break silently. Because the `zhixiangli.com` domain is no longer held, publishing to Maven Central is optional; if a new release is published to Maven Central in the future, it will move to `io.github.zhixiangli` on Maven Central Portal (replacing the retired `oss.sonatype.org`).

## How It Works

### 1. Preprocessing (`CodeSimilarity` and `CodeUtils`)

Calling `CodeSimilarity.get(a, b)` returns `0.0` if either input is `null` or empty. Otherwise it strips C-style comments using `CodeUtils.removeComments` before passing the result to the configured `SimilarityAlgorithm`.

`CodeUtils.removeComments` uses a single-pass state machine that:

- preserves string (`"..."`) and character (`'...'`) literals, including backslash escapes (so `"https://example.com"` stays intact);
- treats block comments (`/* ... */`) as non-nested (so `/*/` does not close itself);
- replaces each `/* ... */` block comment with a single space `' '` so adjacent tokens (such as `int/*c*/x`) do not glue together;
- strips `//` single-line comments while preserving their trailing `\r` or `\n` line breaks.

`CodeUtils.removeBlank` removes Unicode whitespace while preserving supplementary code points via `Character::toString`. Callers inspecting `CodeUtils.removeComments` directly should expect those preserved space and newline separators.

### 2. LCS vs. Cosine Similarity

Both built-in algorithms return a score in `[0.0, 1.0]`, where `1.0` indicates identical normalized input and `0.0` indicates no overlap (or empty/non-matching input after preprocessing).

| Aspect | `LongestCommonSubsequenceSimilarity` (default) | `CosineSimilarity` |
| --- | --- | --- |
| Input representation | Non-whitespace character sequence (`CodeUtils.removeBlank`) | Bag of `[a-zA-Z0-9$_]+` token frequencies (punctuation and operators ignored) |
| Score formula | `2.0 * LCS(a, b) / (m + n)` (where `m`, `n` are non-whitespace lengths) | `dot(a, b) / (Math.sqrt(normA) * Math.sqrt(normB))`, clamped to `[0.0, 1.0]` |
| Order-sensitive | Yes (reordering blocks lowers the score) | No (treats tokens as an unordered frequency map) |
| Time complexity | `O(m * n)` worst case (runs over the differing middle after trimming common prefix and suffix) | `O(len(a) + len(b))` (sequential tokenization and `HashMap` counting) |
| Extra space | `O(min(m, n))` for the rolling single-row DP buffer (`O(m + n)` total including the two stripped strings from `CodeUtils.removeBlank`) | `O(len(a) + len(b))` (stores all matched token substrings in lists, including duplicates, plus frequency maps) |
| Returns `0.0` when | `null`, empty, or whitespace/comment-only | `null`, empty, comment-only, or no `[a-zA-Z0-9$_]+` tokens |

Because both algorithms operate on raw text and identifiers without parsing an AST, **renaming variables or functions lowers both scores**. Also note that `LongestCommonSubsequenceSimilarity` runs DP over UTF-16 `char` values after whitespace removal, and `CosineSimilarity` uses `double` accumulation over `long` token counts to avoid 32-bit integer overflow.

### 3. Custom Algorithms

`CodeSimilarity` accepts any implementation of `SimilarityAlgorithm` (`double get(String a, String b)`) in its constructor or via `setSimilarityAlgorithm(...)`. Both reject `null` with `NullPointerException`.

```java
import com.zhixiangli.code.similarity.CodeSimilarity;

CodeSimilarity exactAfterComments = new CodeSimilarity((a, b) -> a.equals(b) ? 1.0 : 0.0);
```

### Public API Overview

- `com.zhixiangli.code.similarity.CodeSimilarity`: entry point that strips comments and delegates to a `SimilarityAlgorithm` (defaults to `LongestCommonSubsequenceSimilarity`).
- `com.zhixiangli.code.similarity.SimilarityAlgorithm`: functional interface defining `double get(String a, String b)`.
- `com.zhixiangli.code.similarity.strategy.LongestCommonSubsequenceSimilarity`: normalized LCS similarity using prefix/suffix trimming and rolling-row DP.
- `com.zhixiangli.code.similarity.strategy.CosineSimilarity`: bag-of-tokens cosine similarity over `[a-zA-Z0-9$_]+`.
- `com.zhixiangli.code.similarity.common.CodeUtils`: `removeComments`, `removeBlockComments`, `removeSingleLineComments`, and `removeBlank`.

## Planned Follow-Up

The following features are planned for a future release and do **not** exist yet:

- Identifier-normalized tokenization and **Winnowing** (MOSS-style) fingerprinting for Java and C-family code.
- A batch pairwise **CLI** and a single-file **HTML diff report**.

## Comparison with Other Tools

Snapshot as of December 2026:

| Tool | License | Language / Runtime | Dependencies | Key Capability | Latest Release |
| --- | --- | --- | --- | --- | --- |
| `code-similarity` (`master`) | Apache-2.0 | Java (11+ bytecode; JDK 17+ to build) | None at runtime | Readable pairwise LCS and cosine similarity Java library (educational + embeddable) | Unreleased on `master` (legacy `0.0.2`: 2017-01) |
| [jplag/JPlag](https://github.com/jplag/JPlag) | GPL-3.0 | Java (SE 25) | Language parsers (JavaC, ANTLR 4, JavaCC, etc.) | Parser-based plagiarism detection (19 formats + multi-language), CLI, Java API, report viewer UI, optional token normalization | `v6.3.0` (2025-12) |
| [kucherenko/jscpd](https://github.com/kucherenko/jscpd) | MIT | Rust native binary (v5) | Self-contained binary (no runtime deps; crate deps when built from source) | Copy/paste and clone detection across 220+ formats with Rabin-Karp hashing; opt-in Type-2/Type-3 passes | `v5.4.4` (2026-12) |
| [PMD CPD](https://pmd.github.io/pmd/pmd_userdocs_cpd.html) ([pmd/pmd](https://github.com/pmd/pmd)) | BSD-style | Java (8+ runtime; JDK 21+ to build) | PMD distribution / language module JARs | Multi-language copy/paste detection via CLI, Ant task, and Maven plugin | `7.30.0` (2026-11) |

## When NOT to Use

- **High-stakes plagiarism or obfuscated submissions:** Neither algorithm builds an AST or normalizes identifiers, so renaming variables or rewriting control flow lowers scores. Use a parser-based detector such as JPlag instead.
- **Repository-wide duplicate scanning:** `code-similarity` compares two `String` inputs at a time and does not include directory traversal, a CLI, or an HTML report yet. Use PMD CPD or jscpd for repository scans.
- **Non-C-style comment languages:** `CodeUtils.removeComments` strips only `//` and `/* ... */`. Languages such as Python (`#`), SQL (`--`), or HTML (`<!-- -->`) need custom comment stripping first.
- **Latency-sensitive comparisons of very large files with LCS:** While `LongestCommonSubsequenceSimilarity` uses `O(min(m, n))` memory for its DP buffer (`O(m + n)` including the stripped strings), its worst-case runtime remains `O(m * n)` when inputs differ throughout.
- **Strict Maven Central consumption today:** Only the legacy 2017 Java 8 artifact (`0.0.2`, with Apache Commons dependencies) is currently on Maven Central. Use `master` built from source if you need the zero-dependency Java 11 version.

## FAQ

### Why does the Quick Start cosine score print `0.8999999999999998` instead of `0.9`?

Both sample strings contain 10 distinct frequency-1 tokens with 9 shared, so the exact fraction is `9 / 10`. `CosineSimilarity` computes `9.0 / (Math.sqrt(10.0) * Math.sqrt(10.0))` to guard against intermediate overflow or underflow, and in IEEE-754 `double` `Math.sqrt(10.0) * Math.sqrt(10.0)` equals `10.000000000000002`, producing `0.8999999999999998`.

### Is `CosineSimilarity` a cosine similarity or a cosine distance?

It returns **cosine similarity** in `[0.0, 1.0]`, where `1.0` means identical token frequency directions and `0.0` means no shared tokens (cosine distance would be `1.0 - similarity`). An earlier version of this README mislabeled it as "Cosine Distance".

### Should I use Maven Central `0.0.2` or build from `master`?

Build from `master` if you want zero runtime dependencies, Java 11 bytecode, and the comment-stripping, LCS rolling-memory, and cosine fixes. `com.zhixiangli:code-similarity:0.0.2` is a legacy Java 8 build from `2017-01-14` that depends on `commons-lang3:3.5` and `commons-collections4:4.1`. If a future release is optionally published to Maven Central, it will use the `io.github.zhixiangli` namespace.

### Does `code-similarity` handle renamed variables or reformatted code?

It ignores whitespace changes and C-style comments (`//`, `/* ... */`), and `CosineSimilarity` is unaffected by reordering blocks of code. However, renaming variables or functions lowers scores for both LCS and cosine similarity because identifiers are matched verbatim. Identifier normalization and Winnowing are planned as follow-up work.

### How does `CodeUtils.removeComments` treat string literals and adjacent tokens?

It walks the input with a single-pass state machine, preserving `//` and `/*` inside quoted string and character literals (with backslash escapes). Block comments are non-nested and replaced with a single space `' '` so `int/*c*/x` becomes `int x` rather than `intx`. Single-line `//` comments keep their trailing `\r` or `\n` line break.

### When is `code-similarity` a better fit than JPlag?

Choose `code-similarity` when you want a tiny, readable, Apache-2.0, zero-dependency Java 11+ library for teaching, prototyping, or lightweight pairwise scoring inside a JVM app where GPL-3.0 licensing or a Java SE 25 runtime is undesirable. Choose JPlag when you need parser-based plagiarism detection across many languages and an interactive report viewer.

## Contributing & Links

- Contributions are welcome; see [CONTRIBUTING.md](CONTRIBUTING.md).
- Related Java algorithm repository: [zhixiangli/keyword-search](https://github.com/zhixiangli/keyword-search)
- Legacy Maven Central page: [com.zhixiangli:code-similarity](https://central.sonatype.com/artifact/com.zhixiangli/code-similarity)
- More projects: [github.com/zhixiangli](https://github.com/zhixiangli)

## License

Licensed under the Apache License, Version 2.0 (`Apache-2.0`). See [LICENSE](LICENSE) for the full text.
