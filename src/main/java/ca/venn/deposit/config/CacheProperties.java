package ca.venn.deposit.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.cache")
public class CacheProperties {

    private long seenLoadsMaxSize = 2_000_000L;
    private long usageMaxSize = 1_000_000L;
    private long seenLoadsExpireMinutes = 1_440L;
    private long usageExpireMinutes = 180L;

    public long getSeenLoadsMaxSize() {
        return seenLoadsMaxSize;
    }

    public void setSeenLoadsMaxSize(long seenLoadsMaxSize) {
        this.seenLoadsMaxSize = seenLoadsMaxSize;
    }

    public long getUsageMaxSize() {
        return usageMaxSize;
    }

    public void setUsageMaxSize(long usageMaxSize) {
        this.usageMaxSize = usageMaxSize;
    }

    public long getSeenLoadsExpireMinutes() {
        return seenLoadsExpireMinutes;
    }

    public void setSeenLoadsExpireMinutes(long seenLoadsExpireMinutes) {
        this.seenLoadsExpireMinutes = seenLoadsExpireMinutes;
    }

    public long getUsageExpireMinutes() {
        return usageExpireMinutes;
    }

    public void setUsageExpireMinutes(long usageExpireMinutes) {
        this.usageExpireMinutes = usageExpireMinutes;
    }
}
