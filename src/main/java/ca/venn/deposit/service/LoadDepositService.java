package ca.venn.deposit.service;

import ca.venn.deposit.delegate.LoadDepositCache;
import ca.venn.deposit.domain.CustomerDayUsage;
import ca.venn.deposit.dto.LoadRequest;
import ca.venn.deposit.dto.LoadResponse;
import ca.venn.deposit.entity.LoadDeposit;
import ca.venn.deposit.repository.LoadDepositRepository;
import ca.venn.deposit.util.AmountParser;
import ca.venn.deposit.util.TimeUtil;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

@Service
public class LoadDepositService {

    private static final long DAILY_AMOUNT_LIMIT_CENTS = 500_000L;
    private static final long WEEKLY_AMOUNT_LIMIT_CENTS = 2_000_000L;
    private static final long DAILY_COUNT_LIMIT = 3L;

    private final LoadDepositCache loadDepositCache;
    private final LoadDepositRepository loadDepositRepository;

    public LoadDepositService(LoadDepositCache loadDepositCache, LoadDepositRepository loadDepositRepository) {
        this.loadDepositCache = loadDepositCache;
        this.loadDepositRepository = loadDepositRepository;
    }

    public Optional<LoadResponse> process(LoadRequest request) {
        validateRequest(request);

        String customerId = request.getCustomerId();
        String loadId = request.getId();

        if (loadDepositCache.isLoadSeen(customerId, loadId)) {
            return Optional.empty();
        }

        long amountCents = AmountParser.parseCents(request.getLoadAmount());

        Instant eventTime = request.getTime();
        LocalDate utcDay = TimeUtil.toUtcDay(eventTime);
        LocalDate weekStart = TimeUtil.toUtcWeekStart(utcDay);

        CustomerDayUsage dailyUsage = loadDepositCache.getDailyUsage(customerId, utcDay);
        long acceptedWeeklyAmount = loadDepositCache.getWeeklyAcceptedAmount(customerId, weekStart);

        boolean accepted = dailyUsage.getAcceptedAmountCents() + amountCents <= DAILY_AMOUNT_LIMIT_CENTS
                && acceptedWeeklyAmount + amountCents <= WEEKLY_AMOUNT_LIMIT_CENTS
                && dailyUsage.getAcceptedCount() < DAILY_COUNT_LIMIT;

        LoadDeposit loadDeposit = new LoadDeposit();
        loadDeposit.setLoadId(loadId);
        loadDeposit.setCustomerId(customerId);
        loadDeposit.setAmountCents(amountCents);
        loadDeposit.setTimeUtc(eventTime);
        loadDeposit.setAccepted(accepted);

        try {
            loadDepositRepository.save(loadDeposit);
        } catch (DataIntegrityViolationException ex) {
            loadDepositCache.markLoadSeen(customerId, loadId);
            return Optional.empty();
        }

        loadDepositCache.markLoadSeen(customerId, loadId);
        if (accepted) {
            loadDepositCache.putDailyUsage(customerId, utcDay, dailyUsage.increment(amountCents));
            loadDepositCache.putWeeklyAcceptedAmount(customerId, weekStart, acceptedWeeklyAmount + amountCents);
        }

        return Optional.of(new LoadResponse(loadId, customerId, accepted));
    }

    private void validateRequest(LoadRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("request cannot be null");
        }
        if (isBlank(request.getId())) {
            throw new IllegalArgumentException("id is required");
        }
        if (isBlank(request.getCustomerId())) {
            throw new IllegalArgumentException("customer_id is required");
        }
        if (isBlank(request.getLoadAmount())) {
            throw new IllegalArgumentException("load_amount is required");
        }
        if (request.getTime() == null) {
            throw new IllegalArgumentException("time is required");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
