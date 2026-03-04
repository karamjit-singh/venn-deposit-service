package ca.venn.deposit.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

@Configuration
public class CacheConfig {

    public static final String SEEN_LOADS_CACHE = "seenLoads";
    public static final String DAILY_USAGE_CACHE = "dailyUsage";
    public static final String WEEKLY_USAGE_CACHE = "weeklyUsage";

    @Bean
    public CacheManager cacheManager(CacheProperties cacheProperties) {
        CaffeineCache seenLoadsCache = new CaffeineCache(
                SEEN_LOADS_CACHE,
                Caffeine.newBuilder()
                        .maximumSize(cacheProperties.getSeenLoadsMaxSize())
                        .expireAfterAccess(cacheProperties.getSeenLoadsExpireMinutes(), TimeUnit.MINUTES)
                        .build()
        );

        CaffeineCache dailyUsageCache = new CaffeineCache(
                DAILY_USAGE_CACHE,
                Caffeine.newBuilder()
                        .maximumSize(cacheProperties.getUsageMaxSize())
                        .expireAfterAccess(cacheProperties.getUsageExpireMinutes(), TimeUnit.MINUTES)
                        .build()
        );

        CaffeineCache weeklyUsageCache = new CaffeineCache(
                WEEKLY_USAGE_CACHE,
                Caffeine.newBuilder()
                        .maximumSize(cacheProperties.getUsageMaxSize())
                        .expireAfterAccess(cacheProperties.getUsageExpireMinutes(), TimeUnit.MINUTES)
                        .build()
        );

        SimpleCacheManager cacheManager = new SimpleCacheManager();
        cacheManager.setCaches(Arrays.asList(seenLoadsCache, dailyUsageCache, weeklyUsageCache));
        return cacheManager;
    }
}
