/**
 *
 */
package com.zhixiangli.code.similarity;

import com.zhixiangli.code.similarity.strategy.CosineSimilarity;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * @author lizhixiang
 *
 */
public class CodeSimilarityTest {

    private final CodeSimilarity codeSimilarity = new CodeSimilarity();

    @Test
    public void testGetLCS() {

        String a, b;

        a = "";
        b = null;
        assertEquals(0, codeSimilarity.get(a, b), 1e-8);

        a = "fdsa";
        b = "";
        assertEquals(0, codeSimilarity.get(a, b), 1e-8);

        a = null;
        b = "fdsfdsa";
        assertEquals(0, codeSimilarity.get(a, b), 1e-8);

        a = "aaaaaaaaaaaa";
        b = "aaaaaaaa";
        assertEquals((2.0 * b.length()) / (a.length() + b.length()), codeSimilarity.get(a, b), 1e-8);

        a = "abcdefg";
        b = "gfedcba";
        assertEquals(2.0 / (a.length() + b.length()), codeSimilarity.get(a, b), 1e-8);

        a = "abaababacccccc";
        b = "abaaababaaaccacccc";
        assertEquals((2.0 * a.length()) / (a.length() + b.length()), codeSimilarity.get(a, b), 1e-8);

        a = "A,.x?:{}_@$#";
        b = "%^&(()_&^%$#@";
        assertEquals((2.0 * 3) / (a.length() + b.length()), codeSimilarity.get(a, b), 1e-8);

    }

    @Test
    public void testNullSimilarityAlgorithmRejected() {
        assertThrows(NullPointerException.class, () -> new CodeSimilarity(null));
        final CodeSimilarity cs = new CodeSimilarity();
        assertThrows(NullPointerException.class, () -> cs.setSimilarityAlgorithm(null));
        assertEquals(1.0, cs.get("int x = 1;", "int x = 1;"), 1e-12);
    }

    @Test
    public void testReadmeSample() {
        final String a = "public static void main(String[] args) {System.out.println(1);}";
        final String b = "public static void main(String[] args) {System.out.println(2);}";

        final CodeSimilarity lcs = new CodeSimilarity();
        assertEquals((2.0 * 57) / (58 + 58), lcs.get(a, b), 1e-12);

        final CodeSimilarity cosine = new CodeSimilarity(new CosineSimilarity());
        assertEquals(9.0 / (Math.sqrt(10.0) * Math.sqrt(10.0)), cosine.get(a, b), 1e-12);

        lcs.setSimilarityAlgorithm(new CosineSimilarity());
        assertEquals(cosine.get(a, b), lcs.get(a, b), 0.0);
    }

    @Test
    public void testCommentsDoNotGlueTokens() {
        final CodeSimilarity cosine = new CodeSimilarity(new CosineSimilarity());
        assertEquals(1.0, cosine.get("int/*c*/x", "int x"), 1e-12);
        assertEquals(1.0, cosine.get("int//c\nx", "int x"), 1e-12);
        assertEquals(0.0, cosine.get("/* only */", "/* only */"), 0.0);
    }

    @Test
    public void testWorkedExamplesMatchReadmes() throws IOException {
        final String base = "int sum(int a, int b) { int total = a + b; return total; }";
        final String identical = "int sum(int a, int b) { int total = a + b; return total; }";
        final String commentEdited = "/* add */ int sum(int a, int b) { int total = a + b; return total; } // sum";
        final String reformatted = "int sum(int a, int b) {\n    int total=a+b;\n    return total;\n}";
        final String variableRenamed = "int sum(int x, int y) { int result = x + y; return result; }";

        final CodeSimilarity lcs = new CodeSimilarity();
        final CodeSimilarity cosine = new CodeSimilarity(new CosineSimilarity());

        final double identicalLcs = lcs.get(base, identical);
        final double identicalCosine = cosine.get(base, identical);
        assertEquals(1.0, identicalLcs, 0.0);
        assertEquals(1.0, identicalCosine, 0.0);

        final double commentLcs = lcs.get(base, commentEdited);
        final double commentCosine = cosine.get(base, commentEdited);
        assertEquals(1.0, commentLcs, 0.0);
        assertEquals(1.0, commentCosine, 0.0);

        final double reformattedLcs = lcs.get(base, reformatted);
        final double reformattedCosine = cosine.get(base, reformatted);
        assertEquals(1.0, reformattedLcs, 0.0);
        assertEquals(1.0, reformattedCosine, 0.0);

        final double renamedLcs = lcs.get(base, variableRenamed);
        final double renamedCosine = cosine.get(base, variableRenamed);
        assertEquals((2.0 * 32) / (44 + 46), renamedLcs, 0.0);
        assertEquals(18.0 / 30.0, renamedCosine, 0.0);

        final String reformattedCell = "<code>"
                + reformatted.replace("\n    ", "<br>&nbsp;&nbsp;&nbsp;&nbsp;").replace("\n", "<br>")
                + "</code>";

        assertReadmeContainsWorkedExampleRows("README.md", base, new String[] {
            "| Identical | `" + identical + "` | `" + identicalLcs + "` | `" + identicalCosine + "` |",
            "| Comment-edited | `" + commentEdited + "` | `" + commentLcs + "` | `" + commentCosine + "` |",
            "| Reformatted | " + reformattedCell + " | `" + reformattedLcs + "` | `" + reformattedCosine + "` |",
            "| Variable-renamed | `" + variableRenamed + "` | `" + renamedLcs + "` | `" + renamedCosine + "` |"
        });
        assertReadmeContainsWorkedExampleRows("README_zh.md", base, new String[] {
            "| 完全相同 | `" + identical + "` | `" + identicalLcs + "` | `" + identicalCosine + "` |",
            "| 修改注释 | `" + commentEdited + "` | `" + commentLcs + "` | `" + commentCosine + "` |",
            "| 调整格式 | " + reformattedCell + " | `" + reformattedLcs + "` | `" + reformattedCosine + "` |",
            "| 重命名变量 | `" + variableRenamed + "` | `" + renamedLcs + "` | `" + renamedCosine + "` |"
        });
    }

    private static void assertReadmeContainsWorkedExampleRows(
            final String fileName, final String base, final String[] expectedPrefixes) throws IOException {
        final Path path = Paths.get(fileName);
        assertTrue("Expected " + fileName + " to exist at repository root", Files.isRegularFile(path));
        final String content = Files.readString(path, StandardCharsets.UTF_8);
        assertTrue(fileName + " missing baseline snippet", content.contains(base));
        for (final String prefix : expectedPrefixes) {
            assertTrue(fileName + " missing worked example row starting with: " + prefix,
                    content.contains(prefix));
        }
    }
}
