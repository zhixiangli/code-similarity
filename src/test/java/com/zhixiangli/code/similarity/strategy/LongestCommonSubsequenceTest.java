/**
 *
 */
package com.zhixiangli.code.similarity.strategy;

import com.zhixiangli.code.similarity.SimilarityAlgorithm;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * @author lizhixiang
 *
 */
public class LongestCommonSubsequenceTest {

    private SimilarityAlgorithm alg;

    @Test
    public void testGet() {
        String a, b;

        a = "";
        b = "";
        assertEquals(0, alg.get(a, b), 1e-8);

        a = "fdsa";
        b = "";
        assertEquals(0, alg.get(a, b), 1e-8);

        a = "";
        b = "fdsfdsa";
        assertEquals(0, alg.get(a, b), 1e-8);

        a = "aaaaaaaaaaaa";
        b = "aaaaaaaa";
        assertEquals((2.0 * b.length()) / (a.length() + b.length()), alg.get(a, b), 1e-8);

        a = "abcdefg";
        b = "gfedcba";
        assertEquals(2.0 / (a.length() + b.length()), alg.get(a, b), 1e-8);

        a = "abaababacccccc";
        b = "abaaababaaaccacccc";
        assertEquals((2.0 * a.length()) / (a.length() + b.length()), alg.get(a, b), 1e-8);

        a = "A,.x?:{}_@$#";
        b = "%^&(()_&^%$#@";
        assertEquals((2.0 * 3) / (a.length() + b.length()), alg.get(a, b), 1e-8);
    }

    @Test
    public void testEdgeCasesAndPrefixSuffixTrim() {
        assertEquals(0.0, alg.get(null, "abc"), 0.0);
        assertEquals(0.0, alg.get("abc", null), 0.0);
        assertEquals(0.0, alg.get("   \t\n", "abc"), 0.0);
        assertEquals(1.0, alg.get("abcdef", "abcdef"), 0.0);
        assertEquals(1.0, alg.get("a b c", "abc"), 0.0);

        assertEquals((2.0 * 2) / (2 + 3), alg.get("ab", "aba"), 1e-12);
        assertEquals((2.0 * 2) / (3 + 2), alg.get("aba", "ba"), 1e-12);
        assertEquals((2.0 * 5) / (6 + 7), alg.get("ppAZss", "ppYZXss"), 1e-12);
        assertEquals((2.0 * 5) / (7 + 6), alg.get("ppYZXss", "ppAZss"), 1e-12);
        assertEquals((2.0 * 5) / (6 + 7), alg.get("ppAXss", "ppYZXss"), 1e-12);
        assertEquals((2.0 * 1) / (5 + 5), alg.get("12345", "54321"), 1e-12);
    }

    @Test
    public void testLargeStringsWithoutOom() {
        final String a = "ab".repeat(10_000);
        final String b = "ba".repeat(10_000);
        assertEquals((2.0 * 19_999) / 40_000.0, alg.get(a, b), 1e-12);

        final String identical = "x".repeat(20_000);
        assertEquals(1.0, alg.get(identical, identical), 0.0);
    }

    @Before
    public void setUp() {
        alg = new LongestCommonSubsequenceSimilarity();
    }

}
