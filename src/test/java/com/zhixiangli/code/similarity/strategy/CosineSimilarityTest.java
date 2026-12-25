/**
 *
 */
package com.zhixiangli.code.similarity.strategy;

import com.zhixiangli.code.similarity.SimilarityAlgorithm;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * @author lizhixiang
 *
 */
public class CosineSimilarityTest {

    private SimilarityAlgorithm alg;

    @Test
    public void testGet() {
        String a, b;

        a = "b a b";
        b = "a b a";
        assertEquals(4.0 / 5, alg.get(a, b), 1e-8);

        a = "fdsf";
        b = "";
        assertEquals(0, alg.get(a, b), 1e-8);

        a = "";
        b = "fdsfdsfd";
        assertEquals(0, alg.get(a, b), 1e-8);

        a = "aaa";
        b = "aab";
        assertEquals(0, alg.get(a, b), 1e-8);

        a = "a*=b";
        b = "b*=a";
        assertEquals(1, alg.get(a, b), 1e-8);
    }

    @Test
    public void testClampingOverflowAndNulls() {
        final double threeIdentical = alg.get("a b c", "a b c");
        assertTrue(threeIdentical <= 1.0);
        assertEquals(1.0, threeIdentical, 0.0);

        final double fiveIdentical = alg.get("a b c d e", "a b c d e");
        assertTrue(fiveIdentical <= 1.0);
        assertEquals(1.0, fiveIdentical, 1e-12);

        assertEquals(0.0, alg.get("foo bar", "baz qux"), 0.0);
        assertEquals(0.0, alg.get(null, "a"), 0.0);
        assertEquals(0.0, alg.get("a", null), 0.0);
        assertEquals(0.0, alg.get(null, null), 0.0);
        assertEquals(0.0, alg.get("+-*/", "+-*/"), 0.0);

        final String repeated = "x ".repeat(50_000);
        final double selfLarge = alg.get(repeated, repeated);
        assertTrue(selfLarge <= 1.0);
        assertEquals(1.0, selfLarge, 1e-12);
        assertEquals(1.0, alg.get(repeated, "x"), 1e-12);
    }

    @Before
    public void setUp() {
        alg = new CosineSimilarity();
    }

}
