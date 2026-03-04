package ca.venn.deposit.service;

import ca.venn.deposit.dto.LoadRequest;
import ca.venn.deposit.dto.LoadResponse;
import ca.venn.deposit.repository.LoadDepositRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
public class LoadDepositServiceTest {

    @Autowired
    private LoadDepositService loadDepositService;

    @Autowired
    private LoadDepositRepository loadDepositRepository;

    @BeforeEach
    void cleanDatabase() {
        loadDepositRepository.deleteAll();
    }

    @Test
    void declinesWhenDailyAmountWouldExceedLimit() {
        assertAccepted(process(request("1", "100", "$3000.00", "2023-03-01T10:00:00Z")));
        assertDeclined(process(request("2", "100", "$2500.00", "2023-03-01T10:01:00Z")));
    }

    @Test
    void declinesWhenWeeklyAmountWouldExceedLimit() {
        assertAccepted(process(request("1", "200", "$5000.00", "2023-03-06T10:00:00Z")));
        assertAccepted(process(request("2", "200", "$5000.00", "2023-03-07T10:00:00Z")));
        assertAccepted(process(request("3", "200", "$5000.00", "2023-03-08T10:00:00Z")));
        assertAccepted(process(request("4", "200", "$5000.00", "2023-03-09T10:00:00Z")));
        assertDeclined(process(request("5", "200", "$0.01", "2023-03-10T10:00:00Z")));
    }

    @Test
    void declinesFourthAcceptedLoadInSameUtcDay() {
        assertAccepted(process(request("1", "300", "$1.00", "2023-03-01T01:00:00Z")));
        assertAccepted(process(request("2", "300", "$1.00", "2023-03-01T02:00:00Z")));
        assertAccepted(process(request("3", "300", "$1.00", "2023-03-01T03:00:00Z")));
        assertDeclined(process(request("4", "300", "$1.00", "2023-03-01T04:00:00Z")));
    }

    @Test
    void ignoresDuplicateLoadIdPerCustomer() {
        assertAccepted(process(request("dup-1", "400", "$10.00", "2023-03-01T01:00:00Z")));

        Optional<LoadResponse> duplicate = process(request("dup-1", "400", "$15.00", "2023-03-01T01:01:00Z"));
        assertFalse(duplicate.isPresent());
    }

    @Test
    void sameLoadIdAcrossDifferentCustomersIsProcessed() {
        assertAccepted(process(request("shared", "500", "$10.00", "2023-03-01T01:00:00Z")));
        assertAccepted(process(request("shared", "501", "$10.00", "2023-03-01T01:00:01Z")));
    }

    @Test
    void weeklyLimitResetsOnMondayUtc() {
        assertAccepted(process(request("w1m", "600", "$5000.00", "2023-02-27T10:00:00Z")));
        assertAccepted(process(request("w1t", "600", "$5000.00", "2023-02-28T10:00:00Z")));
        assertAccepted(process(request("w1w", "600", "$5000.00", "2023-03-01T10:00:00Z")));
        assertAccepted(process(request("w1h", "600", "$5000.00", "2023-03-02T10:00:00Z")));
        assertDeclined(process(request("w1f", "600", "$0.01", "2023-03-03T10:00:00Z")));
        assertAccepted(process(request("w2m", "600", "$5000.00", "2023-03-06T00:00:00Z")));
    }

    @Test
    void resetsDailyAmountExactlyAtUtcMidnight() {
        assertAccepted(process(request("day-1", "610", "$5000.00", "2023-03-01T23:59:59Z")));
        assertAccepted(process(request("day-2", "610", "$5000.00", "2023-03-02T00:00:00Z")));
    }

    @Test
    void resetsDailyCountExactlyAtUtcMidnight() {
        assertAccepted(process(request("count-1", "611", "$1.00", "2023-03-01T23:59:57Z")));
        assertAccepted(process(request("count-2", "611", "$1.00", "2023-03-01T23:59:58Z")));
        assertAccepted(process(request("count-3", "611", "$1.00", "2023-03-01T23:59:59Z")));
        assertAccepted(process(request("count-4", "611", "$1.00", "2023-03-02T00:00:00Z")));
    }

    @Test
    void weeklyLimitBoundaryUsesMondayMidnightUtc() {
        assertAccepted(process(request("week-1", "612", "$5000.00", "2023-02-27T10:00:00Z")));
        assertAccepted(process(request("week-2", "612", "$5000.00", "2023-02-28T10:00:00Z")));
        assertAccepted(process(request("week-3", "612", "$5000.00", "2023-03-01T10:00:00Z")));
        assertAccepted(process(request("week-4", "612", "$5000.00", "2023-03-02T10:00:00Z")));
        assertDeclined(process(request("week-5", "612", "$0.01", "2023-03-05T23:59:59Z")));
        assertAccepted(process(request("week-6", "612", "$0.01", "2023-03-06T00:00:00Z")));
    }

    @Test
    void rejectsNullRequest() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> loadDepositService.process(null));
        assertEquals("request cannot be null", ex.getMessage());
    }

    @Test
    void rejectsMissingRequiredFields() {
        LoadRequest missingId = validRequest();
        missingId.setId(" ");

        LoadRequest missingCustomer = validRequest();
        missingCustomer.setCustomerId(" ");

        LoadRequest missingAmount = validRequest();
        missingAmount.setLoadAmount(" ");

        LoadRequest missingTime = validRequest();
        missingTime.setTime(null);

        assertEquals(
                "id is required",
                assertThrows(IllegalArgumentException.class, () -> loadDepositService.process(missingId)).getMessage()
        );
        assertEquals(
                "customer_id is required",
                assertThrows(IllegalArgumentException.class, () -> loadDepositService.process(missingCustomer)).getMessage()
        );
        assertEquals(
                "load_amount is required",
                assertThrows(IllegalArgumentException.class, () -> loadDepositService.process(missingAmount)).getMessage()
        );
        assertEquals(
                "time is required",
                assertThrows(IllegalArgumentException.class, () -> loadDepositService.process(missingTime)).getMessage()
        );
    }

    @Test
    void processesDuplicateLoadIdIdempotentlyUnderConcurrency() throws Exception {
        int threadCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Optional<LoadResponse>>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < threadCount; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await(5, TimeUnit.SECONDS);
                    return loadDepositService.process(request("conc-1", "700", "$10.00", "2023-03-01T12:00:00Z"));
                }));
            }

            assertTrue(ready.await(10, TimeUnit.SECONDS), "workers did not become ready in time");
            start.countDown();

            int responsesProduced = 0;
            int acceptedResponses = 0;
            for (Future<Optional<LoadResponse>> future : futures) {
                Optional<LoadResponse> result = future.get(5, TimeUnit.SECONDS);
                if (result.isPresent()) {
                    responsesProduced++;
                    if (result.get().isAccepted()) {
                        acceptedResponses++;
                    }
                }
            }

            long persistedCount = loadDepositRepository.findAll()
                    .stream()
                    .filter(attempt -> "700".equals(attempt.getCustomerId()) && "conc-1".equals(attempt.getLoadId()))
                    .count();

            assertEquals(1, responsesProduced);
            assertEquals(1, acceptedResponses);
            assertEquals(1L, persistedCount);
        } finally {
            executor.shutdownNow();
        }
    }

    private Optional<LoadResponse> process(LoadRequest request) {
        return loadDepositService.process(request);
    }

    private LoadRequest request(String id, String customerId, String loadAmount, String timestamp) {
        LoadRequest request = new LoadRequest();
        request.setId(id);
        request.setCustomerId(customerId);
        request.setLoadAmount(loadAmount);
        request.setTime(Instant.parse(timestamp));
        return request;
    }

    private LoadRequest validRequest() {
        return request("valid-id", "valid-customer", "$10.00", "2023-03-01T10:00:00Z");
    }

    private void assertAccepted(Optional<LoadResponse> decision) {
        assertTrue(decision.isPresent());
        assertTrue(decision.get().isAccepted());
    }

    private void assertDeclined(Optional<LoadResponse> decision) {
        assertTrue(decision.isPresent());
        assertFalse(decision.get().isAccepted());
    }
}
