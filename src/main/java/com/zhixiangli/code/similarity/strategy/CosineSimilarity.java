/**
 *
 */
package com.zhixiangli.code.similarity.strategy;

import com.zhixiangli.code.similarity.SimilarityAlgorithm;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * calculate cosine similarity of two codes
 *
 * @author lizhixiang
 *
 */
public class CosineSimilarity implements SimilarityAlgorithm {

    /**
     * to match variable
     */
    private static final Pattern FEATURE_PATTERN = Pattern.compile("[a-zA-Z0-9$_]+");

    /*
     * (non-Javadoc)
     *
     * @see com.zhixiangli.code.similarity.SimilarityAlgorithm#get(java.lang.String, java.lang.String)
     */
    @Override
    public double get(final String a, final String b) {
        if (a == null || a.isEmpty() || b == null || b.isEmpty()) {
            return 0;
        }

        final List<String> aList = getTerms(a);
        if (aList.isEmpty()) {
            return 0;
        }

        final List<String> bList = getTerms(b);
        if (bList.isEmpty()) {
            return 0;
        }

        return getCosine(getFrequency(aList), getFrequency(bList));
    }

    /**
     *
     * get all variable names
     *
     * @param a source code
     * @return list of variable names
     */
    private List<String> getTerms(final String a) {
        final List<String> termsList = new ArrayList<>();
        final Matcher m = FEATURE_PATTERN.matcher(a);
        while (m.find()) {
            termsList.add(m.group());
        }
        return termsList;
    }

    /**
     *
     * calculate the number of occurrences of each strings
     *
     * @param termsList strings
     * @return the number of occurrences of each strings
     */
    private Map<String, Long> getFrequency(final List<String> termsList) {
        final Map<String, Long> frequency = new HashMap<>();
        for (final String term : termsList) {
            frequency.merge(term, 1L, Long::sum);
        }
        return frequency;
    }

    /**
     *
     * calculate the cosine of two vectors
     *
     * @param aFrequency vector
     * @param bFrequency another vector
     * @return cosine value in [0, 1]
     */
    private double getCosine(final Map<String, Long> aFrequency, final Map<String, Long> bFrequency) {
        final Map<String, Long> smaller = aFrequency.size() <= bFrequency.size() ? aFrequency : bFrequency;
        final Map<String, Long> larger = smaller == aFrequency ? bFrequency : aFrequency;
        double dot = 0.0;
        for (final Map.Entry<String, Long> entry : smaller.entrySet()) {
            final Long other = larger.get(entry.getKey());
            if (other != null) {
                dot += (double) entry.getValue() * other;
            }
        }
        final double normA = getQuadraticSum(aFrequency.values());
        final double normB = getQuadraticSum(bFrequency.values());
        final double denominator = Math.sqrt(normA) * Math.sqrt(normB);
        if (denominator == 0.0) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, dot / denominator));
    }

    private double getQuadraticSum(final Collection<Long> collection) {
        double sum = 0.0;
        for (final long count : collection) {
            sum += (double) count * count;
        }
        return sum;
    }
}
