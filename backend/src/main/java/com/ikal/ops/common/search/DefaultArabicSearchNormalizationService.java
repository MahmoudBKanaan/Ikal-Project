package com.ikal.ops.common.search;

import org.springframework.stereotype.Service;

/**
 * Default reusable Arabic search normalization service (SKB §8.6).
 *
 * <p><strong>Add reusable Arabic search normalization service.</strong>
 *
 * <p>Delegates to {@link ArabicSearchNormalizer} so domain entities and Flyway backfill share one
 * rule set.
 */
@Service
public class DefaultArabicSearchNormalizationService implements ArabicSearchNormalizationService {

    @Override
    public String normalizeForSearch(String original) {
        return ArabicSearchNormalizer.normalizeForSearch(original);
    }

    @Override
    public String normalizeForPhoneOrOrderSearch(String original) {
        return ArabicSearchNormalizer.normalizeForPhoneOrOrderSearch(original);
    }

    @Override
    public boolean matchesNormalized(String query, String candidate) {
        if (query == null && candidate == null) {
            return true;
        }
        if (query == null || candidate == null) {
            return false;
        }
        String nq = normalizeForSearch(query);
        String nc = normalizeForSearch(candidate);
        if (nq.isEmpty() && nc.isEmpty()) {
            return true;
        }
        return nc.contains(nq) || nq.contains(nc);
    }
}
