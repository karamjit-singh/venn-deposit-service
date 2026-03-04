package ca.venn.deposit.domain;

public class CustomerDayUsage {

    private final long acceptedAmountCents;
    private final long acceptedCount;

    public CustomerDayUsage(long acceptedAmountCents, long acceptedCount) {
        this.acceptedAmountCents = acceptedAmountCents;
        this.acceptedCount = acceptedCount;
    }

    public long getAcceptedAmountCents() {
        return acceptedAmountCents;
    }

    public long getAcceptedCount() {
        return acceptedCount;
    }

    public CustomerDayUsage increment(long amountCents) {
        return new CustomerDayUsage(acceptedAmountCents + amountCents, acceptedCount + 1);
    }
}
