/**
 *
 */
package com.zhixiangli.code.similarity;

import com.zhixiangli.code.similarity.common.CodeUtils;
import com.zhixiangli.code.similarity.strategy.LongestCommonSubsequenceSimilarity;

import java.util.Objects;

/**
 *
 * api of code similarity
 *
 * @author lizhixiang
 *
 */
public class CodeSimilarity {

    /**
     * algorithm implement
     */
    private SimilarityAlgorithm similarityAlgorithm;

    public CodeSimilarity() {
        this(new LongestCommonSubsequenceSimilarity());
    }

    /**
     * @param similarityAlgorithm algorithm to be used.
     */
    public CodeSimilarity(final SimilarityAlgorithm similarityAlgorithm) {
        this.similarityAlgorithm = Objects.requireNonNull(similarityAlgorithm, "similarityAlgorithm must not be null");
    }

    /**
     *
     * get code similarity
     *
     * @param a source code
     * @param b another source code
     * @return similarity, which is in [0, 1]
     */
    public double get(final String a, final String b) {
        if (isEmpty(a) || isEmpty(b)) {
            return 0;
        }
        final String aAfter = CodeUtils.removeComments(a);
        final String bAfter = CodeUtils.removeComments(b);
        return similarityAlgorithm.get(aAfter, bAfter);
    }

    /**
     * @param similarityAlgorithm the similarityAlgorithm to set
     */
    public void setSimilarityAlgorithm(final SimilarityAlgorithm similarityAlgorithm) {
        this.similarityAlgorithm = Objects.requireNonNull(similarityAlgorithm, "similarityAlgorithm must not be null");
    }

    private static boolean isEmpty(final String s) {
        return s == null || s.isEmpty();
    }

}
