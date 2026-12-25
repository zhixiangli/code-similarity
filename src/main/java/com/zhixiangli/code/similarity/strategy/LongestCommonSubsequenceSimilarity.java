/**
 *
 */
package com.zhixiangli.code.similarity.strategy;

import com.zhixiangli.code.similarity.SimilarityAlgorithm;
import com.zhixiangli.code.similarity.common.CodeUtils;

/**
 * calculate longest common subsequence of two codes
 *
 * @author lizhixiang
 *
 */
public class LongestCommonSubsequenceSimilarity implements SimilarityAlgorithm {

    /*
     * (non-Javadoc)
     *
     * @see com.zhixiangli.code.similarity.SimilarityAlgorithm#get(java.lang.String, java.lang.String)
     */
    @Override
    public double get(final String a, final String b) {
        final String aAfter = CodeUtils.removeBlank(a);
        if (aAfter == null || aAfter.isEmpty()) {
            return 0;
        }

        final String bAfter = CodeUtils.removeBlank(b);
        if (bAfter == null || bAfter.isEmpty()) {
            return 0;
        }

        return (2.0 * getLCS(aAfter, bAfter)) / ((double) aAfter.length() + bAfter.length());
    }

    /**
     *
     * Dynamic programming is used to implement the longest common subsequence
     *
     * @param a source code
     * @param b another source code
     * @return longest common subsequence
     */
    private int getLCS(final String a, final String b) {
        int aEnd = a.length();
        int bEnd = b.length();
        int start = 0;

        while (start < aEnd && start < bEnd && a.charAt(start) == b.charAt(start)) {
            start++;
        }
        while (aEnd > start && bEnd > start && a.charAt(aEnd - 1) == b.charAt(bEnd - 1)) {
            aEnd--;
            bEnd--;
        }

        final int common = start + (a.length() - aEnd);
        int aLen = aEnd - start;
        int bLen = bEnd - start;
        if (aLen == 0 || bLen == 0) {
            return common;
        }

        String longer = a;
        String shorter = b;
        if (aLen < bLen) {
            longer = b;
            shorter = a;
            final int tmp = aLen;
            aLen = bLen;
            bLen = tmp;
        }

        final char[] shorterChars = shorter.substring(start, start + bLen).toCharArray();
        final int[] dp = new int[bLen + 1];
        for (int i = 0; i < aLen; i++) {
            final char ca = longer.charAt(start + i);
            int prevDiag = 0;
            for (int j = 0; j < bLen; j++) {
                final int saved = dp[j + 1];
                if (ca == shorterChars[j]) {
                    dp[j + 1] = prevDiag + 1;
                } else if (dp[j] > dp[j + 1]) {
                    dp[j + 1] = dp[j];
                }
                prevDiag = saved;
            }
        }
        return common + dp[bLen];
    }
}
