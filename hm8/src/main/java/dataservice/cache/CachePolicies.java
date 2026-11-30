package dataservice.cache;

import java.util.Optional;

public final class CachePolicies {
    private CachePolicies() {
    }

    public static CachePolicy allResults() {
        return CachePolicies::cacheAll;
    }

    public static CachePolicy presentResultsOnly() {
        return CachePolicies::cacheIfPresent;
    }

    private static boolean cacheAll(String key, Optional<String> result) {
        return true;
    }

    private static boolean cacheIfPresent(String key, Optional<String> result) {
        return result.isPresent();
    }
}
