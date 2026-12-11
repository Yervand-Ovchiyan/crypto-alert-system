package com.ovchiyan.cryptoalert.alert;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

/**
 * Body of POST /alerts. symbol and type are plain strings, so a bad value gets our own clear
 * 400 message from AlertService instead of a JSON parse error.
 */
public record CreateAlertRequest(
        @Schema(example = "BTC", allowableValues = {"BTC", "ETH", "SOL"})
        String symbol,
        @Schema(example = "PERCENT_DROP", allowableValues = {"PRICE_ABOVE", "PRICE_BELOW", "PERCENT_DROP"})
        String type,
        @Schema(example = "1", description = "Dollars for PRICE_ABOVE and PRICE_BELOW. Percent (above 0, at most 100) for PERCENT_DROP.")
        BigDecimal threshold) {
}
