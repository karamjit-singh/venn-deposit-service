package ca.venn.deposit.util;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class AmountParserTest {

    @ParameterizedTest
    @CsvSource({
            "$0.01,1",
            "$1.00,100",
            "$1,100",
            "$1234.56,123456",
            "$5000.00,500000"
    })
    void parsesValidAmountsToCents(String amount, long expectedCents) {
        assertEquals(expectedCents, AmountParser.parseCents(amount));
    }

    @ParameterizedTest
    @MethodSource("invalidAmountCases")
    void rejectsInvalidAmounts(String amount, Class<? extends Throwable> exceptionType) {
        assertThrows(exceptionType, () -> AmountParser.parseCents(amount));
    }

    private static Stream<Arguments> invalidAmountCases() {
        return Stream.of(
                Arguments.of(null, IllegalArgumentException.class),
                Arguments.of("1.00", IllegalArgumentException.class),
                Arguments.of("$0.00", IllegalArgumentException.class),
                Arguments.of("$-1.00", IllegalArgumentException.class),
                Arguments.of("$1.001", ArithmeticException.class),
                Arguments.of("$abc", NumberFormatException.class),
                Arguments.of("$", NumberFormatException.class)
        );
    }
}
