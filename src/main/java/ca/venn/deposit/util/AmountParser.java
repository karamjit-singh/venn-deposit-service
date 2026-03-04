package ca.venn.deposit.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class AmountParser {

    private AmountParser() {
    }

    public static long parseCents(String amount) {
        if (amount == null || !amount.startsWith("$")) {
            throw new IllegalArgumentException("load_amount must start with $");
        }

        BigDecimal decimal = new BigDecimal(amount.substring(1)).setScale(2, RoundingMode.UNNECESSARY);
        long cents = decimal.movePointRight(2).longValueExact();

        if (cents <= 0) {
            throw new IllegalArgumentException("load_amount must be greater than 0");
        }

        return cents;
    }
}
