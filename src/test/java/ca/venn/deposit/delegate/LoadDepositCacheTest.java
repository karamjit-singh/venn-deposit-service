package ca.venn.deposit.delegate;

import ca.venn.deposit.config.CacheConfig;
import ca.venn.deposit.domain.CustomerDayUsage;
import ca.venn.deposit.repository.LoadDepositRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@SpringBootTest
public class LoadDepositCacheTest {

    @MockitoBean
    private LoadDepositRepository loadDepositRepository;

    @Autowired
    private LoadDepositCache loadDepositCache;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void setUp() {
        clearCache(CacheConfig.SEEN_LOADS_CACHE);
        clearCache(CacheConfig.DAILY_USAGE_CACHE);
        clearCache(CacheConfig.WEEKLY_USAGE_CACHE);
    }

    private void clearCache(String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
        }
    }

    @Test
    void cachesDuplicateLookups() {
        when(loadDepositRepository.existsByCustomerIdAndLoadId("100", "abc")).thenReturn(true);

        assertTrue(loadDepositCache.isLoadSeen("100", "abc"));
        assertTrue(loadDepositCache.isLoadSeen("100", "abc"));

        verify(loadDepositRepository, times(1)).existsByCustomerIdAndLoadId("100", "abc");
    }

    @Test
    void cachesDailyAndWeeklyUsageAndSupportsWriteThroughUpdates() {
        LocalDate utcDay = LocalDate.parse("2023-03-01");
        LocalDate weekStart = LocalDate.parse("2023-02-27");
        Instant dayStart = Instant.parse("2023-03-01T00:00:00Z");
        Instant dayEnd = Instant.parse("2023-03-02T00:00:00Z");
        Instant weekStartInstant = Instant.parse("2023-02-27T00:00:00Z");
        Instant weekEnd = Instant.parse("2023-03-06T00:00:00Z");

        when(loadDepositRepository.sumAcceptedAmountByCustomerInRange("200", dayStart, dayEnd)).thenReturn(300_00L);
        when(loadDepositRepository.countAcceptedByCustomerInRange("200", dayStart, dayEnd)).thenReturn(2L);
        when(loadDepositRepository.sumAcceptedAmountByCustomerInRange("200", weekStartInstant, weekEnd)).thenReturn(700_00L);

        CustomerDayUsage initialDayUsage = loadDepositCache.getDailyUsage("200", utcDay);
        long initialWeekUsage = loadDepositCache.getWeeklyAcceptedAmount("200", weekStart);

        assertEquals(300_00L, initialDayUsage.getAcceptedAmountCents());
        assertEquals(2L, initialDayUsage.getAcceptedCount());
        assertEquals(700_00L, initialWeekUsage);

        loadDepositCache.putDailyUsage("200", utcDay, initialDayUsage.increment(100_00L));
        loadDepositCache.putWeeklyAcceptedAmount("200", weekStart, initialWeekUsage + 100_00L);

        CustomerDayUsage updatedDayUsage = loadDepositCache.getDailyUsage("200", utcDay);
        long updatedWeekUsage = loadDepositCache.getWeeklyAcceptedAmount("200", weekStart);

        assertEquals(400_00L, updatedDayUsage.getAcceptedAmountCents());
        assertEquals(3L, updatedDayUsage.getAcceptedCount());
        assertEquals(800_00L, updatedWeekUsage);

        verify(loadDepositRepository, times(1)).sumAcceptedAmountByCustomerInRange("200", dayStart, dayEnd);
        verify(loadDepositRepository, times(1)).countAcceptedByCustomerInRange("200", dayStart, dayEnd);
        verify(loadDepositRepository, times(1)).sumAcceptedAmountByCustomerInRange("200", weekStartInstant, weekEnd);
    }
}
