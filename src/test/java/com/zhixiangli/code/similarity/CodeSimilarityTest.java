/**
 *
 */
package com.zhixiangli.code.similarity;

import com.zhixiangli.code.similarity.strategy.CosineSimilarity;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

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
}
