package ca.venn.deposit.delegate;

import ca.venn.deposit.config.CacheConfig;
import ca.venn.deposit.domain.CustomerDayUsage;
import ca.venn.deposit.repository.LoadDepositRepository;
import ca.venn.deposit.util.TimeUtil;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;

@Component
public class LoadDepositCache {

    private final LoadDepositRepository loadDepositRepository;

    public LoadDepositCache(LoadDepositRepository loadDepositRepository) {
        this.loadDepositRepository = loadDepositRepository;
    }

    @Cacheable(cacheNames = CacheConfig.SEEN_LOADS_CACHE, key = "#customerId + '|' + #loadId")
    public boolean isLoadSeen(String customerId, String loadId) {
        return loadDepositRepository.existsByCustomerIdAndLoadId(customerId, loadId);
    }

    @Cacheable(cacheNames = CacheConfig.DAILY_USAGE_CACHE, key = "#customerId + '|' + #utcDay")
    public CustomerDayUsage getDailyUsage(String customerId, LocalDate utcDay) {
        Instant dayStartInclusive = TimeUtil.startOfUtcDay(utcDay);
        Instant dayEndExclusive = TimeUtil.endOfUtcDay(utcDay);
        return new CustomerDayUsage(
                loadDepositRepository.sumAcceptedAmountByCustomerInRange(customerId, dayStartInclusive, dayEndExclusive),
                loadDepositRepository.countAcceptedByCustomerInRange(customerId, dayStartInclusive, dayEndExclusive)
        );
    }

    @Cacheable(cacheNames = CacheConfig.WEEKLY_USAGE_CACHE, key = "#customerId + '|' + #weekStart")
    public long getWeeklyAcceptedAmount(String customerId, LocalDate weekStart) {
        Instant weekStartInclusive = TimeUtil.startOfUtcDay(weekStart);
        Instant weekEndExclusive = TimeUtil.endOfUtcWeek(weekStart);
        return loadDepositRepository.sumAcceptedAmountByCustomerInRange(customerId, weekStartInclusive, weekEndExclusive);
    }

    @CachePut(cacheNames = CacheConfig.SEEN_LOADS_CACHE, key = "#customerId + '|' + #loadId")
    public boolean markLoadSeen(String customerId, String loadId) {
        return true;
    }

    @CachePut(cacheNames = CacheConfig.DAILY_USAGE_CACHE, key = "#customerId + '|' + #utcDay")
    public CustomerDayUsage putDailyUsage(String customerId, LocalDate utcDay, CustomerDayUsage usage) {
        return usage;
    }

    @CachePut(cacheNames = CacheConfig.WEEKLY_USAGE_CACHE, key = "#customerId + '|' + #weekStart")
    public long putWeeklyAcceptedAmount(String customerId, LocalDate weekStart, long amount) {
        return amount;
    }
}
