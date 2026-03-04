package ca.venn.deposit.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "load_deposit",
        uniqueConstraints = @UniqueConstraint(name = "uk_customer_load", columnNames = {"customer_id", "load_id"}),
        indexes = {
                @Index(name = "idx_customer_accepted_time", columnList = "customer_id,accepted,time_utc")
        }
)
public class LoadDeposit {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "load_id", nullable = false, length = 64)
        private String loadId;

        @Column(name = "customer_id", nullable = false, length = 64)
        private String customerId;

        @Column(name = "amount_cents", nullable = false)
        private long amountCents;

        @Column(name = "time_utc", nullable = false)
        private Instant timeUtc;

        @Column(name = "accepted", nullable = false)
        private boolean accepted;

        public Long getId() {
                return id;
        }

        public void setId(Long id) {
                this.id = id;
        }

        public String getLoadId() {
                return loadId;
        }

        public void setLoadId(String loadId) {
                this.loadId = loadId;
        }

        public String getCustomerId() {
                return customerId;
        }

        public void setCustomerId(String customerId) {
                this.customerId = customerId;
        }

        public long getAmountCents() {
                return amountCents;
        }

        public void setAmountCents(long amountCents) {
                this.amountCents = amountCents;
        }

        public Instant getTimeUtc() {
                return timeUtc;
        }

        public void setTimeUtc(Instant timeUtc) {
                this.timeUtc = timeUtc;
        }

        public boolean isAccepted() {
                return accepted;
        }

        public void setAccepted(boolean accepted) {
                this.accepted = accepted;
        }
}
