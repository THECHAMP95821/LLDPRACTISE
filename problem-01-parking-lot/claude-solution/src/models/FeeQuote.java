package models;

import java.time.Duration;

/** Result of a pricing computation. Money is in paise (long) - never floating point. */
public record FeeQuote(Duration billedDuration, long amountPaise) {
    public FeeQuote {
        if (billedDuration.isNegative() || amountPaise < 0) throw new IllegalArgumentException("negative quote");
    }
}
