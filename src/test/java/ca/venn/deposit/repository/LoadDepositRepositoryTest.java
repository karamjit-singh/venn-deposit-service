package ca.venn.deposit.repository;

import ca.venn.deposit.entity.LoadDeposit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
public class LoadDepositRepositoryTest {

    @Autowired
    private LoadDepositRepository loadDepositRepository;

    @Test
    void dailyRangeAggregatesUseStartInclusiveAndEndExclusive() {
        Instant dayStart = Instant.parse("2023-03-01T00:00:00Z");
        Instant dayEnd = Instant.parse("2023-03-02T00:00:00Z");

        loadDepositRepository.save(attempt("d-1", "100", 100_00L, true, "2023-03-01T00:00:00Z"));
        loadDepositRepository.save(attempt("d-2", "100", 200_00L, true, "2023-03-01T12:00:00Z"));
        loadDepositRepository.save(attempt("d-3", "100", 300_00L, true, "2023-03-02T00:00:00Z"));
        loadDepositRepository.save(attempt("d-4", "100", 400_00L, false, "2023-03-01T10:00:00Z"));
        loadDepositRepository.save(attempt("d-5", "999", 500_00L, true, "2023-03-01T10:00:00Z"));

        long sum = loadDepositRepository.sumAcceptedAmountByCustomerInRange("100", dayStart, dayEnd);
        long count = loadDepositRepository.countAcceptedByCustomerInRange("100", dayStart, dayEnd);

        assertEquals(300_00L, sum);
        assertEquals(2L, count);
    }

    @Test
    void weeklyRangeAggregatesExcludeNextWeekBoundary() {
        Instant weekStart = Instant.parse("2023-02-27T00:00:00Z");
        Instant weekEnd = Instant.parse("2023-03-06T00:00:00Z");

        loadDepositRepository.save(attempt("w-1", "200", 100_00L, true, "2023-02-27T00:00:00Z"));
        loadDepositRepository.save(attempt("w-2", "200", 200_00L, true, "2023-03-05T23:59:59Z"));
        loadDepositRepository.save(attempt("w-3", "200", 300_00L, true, "2023-03-06T00:00:00Z"));

        long sum = loadDepositRepository.sumAcceptedAmountByCustomerInRange("200", weekStart, weekEnd);
        long count = loadDepositRepository.countAcceptedByCustomerInRange("200", weekStart, weekEnd);

        assertEquals(300_00L, sum);
        assertEquals(2L, count);
    }

    private LoadDeposit attempt(String loadId, String customerId, long amountCents, boolean accepted, String timeUtc) {
        LoadDeposit loadDeposit = new LoadDeposit();
        loadDeposit.setLoadId(loadId);
        loadDeposit.setCustomerId(customerId);
        loadDeposit.setAmountCents(amountCents);
        loadDeposit.setAccepted(accepted);
        loadDeposit.setTimeUtc(Instant.parse(timeUtc));
        return loadDeposit;
    }
}
