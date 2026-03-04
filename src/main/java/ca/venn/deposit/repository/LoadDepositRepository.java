package ca.venn.deposit.repository;

import ca.venn.deposit.entity.LoadDeposit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface LoadDepositRepository extends JpaRepository<LoadDeposit, Long> {

    boolean existsByCustomerIdAndLoadId(String customerId, String loadId);

    @Query(
            "select coalesce(sum(l.amountCents), 0) from LoadDeposit l "
                    + "where l.customerId = :customerId and l.accepted = true "
                    + "and l.timeUtc >= :startInclusive and l.timeUtc < :endExclusive"
    )
    long sumAcceptedAmountByCustomerInRange(
            @Param("customerId") String customerId,
            @Param("startInclusive") Instant startInclusive,
            @Param("endExclusive") Instant endExclusive
    );

    @Query(
            "select count(l) from LoadDeposit l "
                    + "where l.customerId = :customerId and l.accepted = true "
                    + "and l.timeUtc >= :startInclusive and l.timeUtc < :endExclusive"
    )
    long countAcceptedByCustomerInRange(
            @Param("customerId") String customerId,
            @Param("startInclusive") Instant startInclusive,
            @Param("endExclusive") Instant endExclusive
    );
}
