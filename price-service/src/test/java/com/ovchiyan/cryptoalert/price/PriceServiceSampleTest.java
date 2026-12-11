package com.ovchiyan.cryptoalert.price;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.ovchiyan.cryptoalert.common.event.PriceSource;
import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;

/**
 * Demo mode with the real sample-prices.json, plus the window high and history rules.
 * Each test gets a fresh context, so the script always starts at step 1 with an empty history.
 */
@SpringBootTest(properties = "price.source=sample")
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PriceServiceSampleTest {

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @MockitoBean
    Clock clock;

    @Autowired
    PriceService priceService;

    @Autowired
    JsonMapper jsonMapper;

    private Instant now = Instant.parse("2026-12-10T12:00:00Z");

    @BeforeEach
    void setUp() {
        when(clock.instant()).thenAnswer(invocation -> now);
    }

    @Test
    void firstPollPublishesStepOneOfTheScriptLabeledSample() {
        priceService.pollOnce();

        List<PriceUpdatedEvent> events = published();
        assertThat(events).extracting(PriceUpdatedEvent::symbol).containsExactly("BTC", "ETH", "SOL");
        assertThat(events.get(0).price()).isEqualByComparingTo("46800.00");
        assertThat(events.get(1).price()).isEqualByComparingTo("1446.50");
        assertThat(events.get(2).price()).isEqualByComparingTo("57.80");
        assertThat(events).extracting(PriceUpdatedEvent::source).containsOnly(PriceSource.SAMPLE);
    }

    @Test
    void scriptHasTheBtcDipEthDropAndSolRiseUsedByTheDemo() {
        pollSteps(13);

        List<PriceUpdatedEvent> btc = forSymbol("BTC");
        assertThat(btc.get(3).price()).isEqualByComparingTo("47000.00");
        assertThat(btc.get(6).price()).isEqualByComparingTo("46400.00");
        assertThat(btc.get(8).price()).isEqualByComparingTo("45900.00");
        assertThat(forSymbol("ETH").get(9).price()).isEqualByComparingTo("1398.40");
        assertThat(forSymbol("SOL").get(9).price()).isEqualByComparingTo("60.15");
    }

    @Test
    void scriptStartsOverAfterTheLastStep() {
        pollSteps(21);

        List<PriceUpdatedEvent> btc = forSymbol("BTC");
        assertThat(btc).hasSize(21);
        assertThat(btc.get(20).price()).isEqualByComparingTo(btc.get(0).price());
        assertThat(forSymbol("ETH").get(20).price()).isEqualByComparingTo("1446.50");
    }

    @Test
    void windowHighIncludesTheCurrentPrice() {
        pollSteps(4);

        PriceUpdatedEvent stepFour = forSymbol("BTC").get(3);
        assertThat(stepFour.price()).isEqualByComparingTo("47000.00");
        assertThat(stepFour.windowHigh()).isEqualByComparingTo("47000.00");
    }

    @Test
    void windowHighIsTheHighestPriceInTheLast60Minutes() {
        pollSteps(9);

        PriceUpdatedEvent stepNine = forSymbol("BTC").get(8);
        assertThat(stepNine.price()).isEqualByComparingTo("45900.00");
        assertThat(stepNine.windowHigh()).isEqualByComparingTo("47000.00");
    }

    @Test
    void windowHighStillCountsAPriceExactly60MinutesOld() {
        pollSteps(4);
        now = now.plus(Duration.ofMinutes(60)).minus(Duration.ofSeconds(9));

        priceService.pollOnce();

        PriceUpdatedEvent stepFive = forSymbol("BTC").get(4);
        assertThat(stepFive.price()).isEqualByComparingTo("46950.00");
        assertThat(stepFive.windowHigh()).isEqualByComparingTo("47000.00");
    }

    @Test
    void windowHighDropsPricesOlderThan60Minutes() {
        pollSteps(4);
        now = now.plus(Duration.ofMinutes(61));

        priceService.pollOnce();

        PriceUpdatedEvent stepFive = forSymbol("BTC").get(4);
        assertThat(stepFive.windowHigh()).isEqualByComparingTo("46950.00");
    }

    @Test
    void historyReturnsOldestFirstAndIgnoresSymbolCase() {
        pollSteps(3);

        List<PriceResponse> history = priceService.history("btc", 60);

        assertThat(history).extracting(PriceResponse::price)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("46800"), new BigDecimal("46850"),
                        new BigDecimal("46920"));
        assertThat(history).extracting(PriceResponse::source).containsOnly(PriceSource.SAMPLE);
    }

    @Test
    void historyOnlyReturnsTheRequestedMinutes() {
        priceService.pollOnce();
        now = now.plus(Duration.ofMinutes(30));
        priceService.pollOnce();

        assertThat(priceService.history("BTC", 10)).hasSize(1);
        assertThat(priceService.history("BTC", 60)).hasSize(2);
    }

    @Test
    void historyForAnUnknownCoinIsEmpty() {
        priceService.pollOnce();

        assertThat(priceService.history("DOGE", 60)).isEmpty();
    }

    @Test
    void cleanupKeepsPricesExactly24HoursOld() {
        priceService.pollOnce();
        now = now.plus(Duration.ofHours(24));

        assertThat(priceService.deleteOldHistory()).isZero();
    }

    @Test
    void cleanupDeletesOnlyPricesOlderThan24Hours() {
        priceService.pollOnce();
        now = now.plus(Duration.ofHours(24));
        priceService.pollOnce();
        now = now.plus(Duration.ofSeconds(1));

        int deleted = priceService.deleteOldHistory();

        assertThat(deleted).isEqualTo(3);
        assertThat(priceService.history("BTC", 48 * 60)).hasSize(1);
    }

    private void pollSteps(int steps) {
        for (int i = 0; i < steps; i++) {
            priceService.pollOnce();
            now = now.plus(Duration.ofSeconds(3));
        }
    }

    private List<PriceUpdatedEvent> published() {
        return PublishedPrices.events(rabbitTemplate, jsonMapper);
    }

    private List<PriceUpdatedEvent> forSymbol(String symbol) {
        return published().stream().filter(event -> event.symbol().equals(symbol)).toList();
    }
}
