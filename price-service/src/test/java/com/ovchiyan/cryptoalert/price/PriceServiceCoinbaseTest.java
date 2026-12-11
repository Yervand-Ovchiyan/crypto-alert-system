package com.ovchiyan.cryptoalert.price;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.ovchiyan.cryptoalert.common.event.PriceSource;
import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;

/**
 * Live mode against a fake Coinbase that serves the saved real responses.
 * Each test gets a fresh context, so the price cache always starts empty.
 */
@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PriceServiceCoinbaseTest {

    private static final FakeCoinbaseServer coinbase = FakeCoinbaseServer.start();

    @DynamicPropertySource
    static void pointAtFakeCoinbase(DynamicPropertyRegistry registry) {
        registry.add("price.source", () -> "coinbase");
        registry.add("price.coinbase-url", coinbase::url);
        registry.add("price.coinbase-timeout", () -> "200ms");
    }

    @AfterAll
    static void stopFakeCoinbase() {
        coinbase.stop();
    }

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
        coinbase.setMode(FakeCoinbaseServer.Mode.OK);
        when(clock.instant()).thenAnswer(invocation -> now);
    }

    @Test
    void pollReadsCoinbaseAmountsExactlyAndPublishesLivePrices() {
        priceService.pollOnce();

        List<PriceUpdatedEvent> events = published();
        assertThat(events).extracting(PriceUpdatedEvent::symbol).containsExactly("BTC", "ETH", "SOL");
        assertThat(events.get(0).price()).isEqualByComparingTo("46791.205");
        assertThat(events.get(1).price()).isEqualByComparingTo("1446.645");
        assertThat(events.get(2).price()).isEqualByComparingTo("57.81");
        assertThat(events).allSatisfy(event -> {
            assertThat(event.source()).isEqualTo(PriceSource.LIVE);
            assertThat(event.currency()).isEqualTo("USD");
            assertThat(event.windowMinutes()).isEqualTo(60);
            assertThat(event.windowHigh()).isEqualByComparingTo(event.price());
            assertThat(event.observedAt()).isEqualTo(now);
            assertThat(event.eventId()).isNotNull();
        });
    }

    @Test
    void pollPublishesEachCoinWithItsOwnRoutingKey() {
        priceService.pollOnce();

        assertThat(PublishedPrices.routingKeys(rabbitTemplate)).containsExactly("price.BTC", "price.ETH", "price.SOL");
    }

    @Test
    void serverErrorAfterGoodPollPublishesCachedPrice() {
        priceService.pollOnce();
        coinbase.setMode(FakeCoinbaseServer.Mode.SERVER_ERROR);
        now = now.plus(Duration.ofSeconds(15));

        priceService.pollOnce();

        List<PriceUpdatedEvent> second = published().subList(3, 6);
        assertThat(second).extracting(PriceUpdatedEvent::source).containsOnly(PriceSource.CACHED);
        assertThat(second.get(0).price()).isEqualByComparingTo("46791.205");
        assertThat(second.get(0).observedAt()).isEqualTo(now);
    }

    @Test
    void timeoutAfterGoodPollPublishesCachedPrice() {
        priceService.pollOnce();
        coinbase.setMode(FakeCoinbaseServer.Mode.SLOW);
        now = now.plus(Duration.ofSeconds(15));

        priceService.pollOnce();

        List<PriceUpdatedEvent> second = published().subList(3, 6);
        assertThat(second).extracting(PriceUpdatedEvent::source).containsOnly(PriceSource.CACHED);
        assertThat(second.get(2).price()).isEqualByComparingTo("57.81");
    }

    @Test
    void failureWithNothingCachedSkipsEveryCoin() {
        coinbase.setMode(FakeCoinbaseServer.Mode.SERVER_ERROR);

        priceService.pollOnce();

        assertThat(published()).isEmpty();
        assertThat(priceService.latestPrices()).isEmpty();
    }

    @Test
    void responseWithoutAmountCountsAsFailure() {
        coinbase.setMode(FakeCoinbaseServer.Mode.NO_AMOUNT);

        priceService.pollOnce();

        assertThat(published()).isEmpty();
    }

    @Test
    void liveModeNeverSwitchesToSampleWhenCoinbaseFails() {
        priceService.pollOnce();
        coinbase.setMode(FakeCoinbaseServer.Mode.SERVER_ERROR);
        priceService.pollOnce();
        priceService.pollOnce();

        assertThat(published()).extracting(PriceUpdatedEvent::source).doesNotContain(PriceSource.SAMPLE);
    }

    @Test
    void latestPricesShowsTheNewestPriceAndItsSource() {
        priceService.pollOnce();
        coinbase.setMode(FakeCoinbaseServer.Mode.SERVER_ERROR);
        now = now.plus(Duration.ofSeconds(15));
        priceService.pollOnce();

        List<PriceResponse> latest = priceService.latestPrices();

        assertThat(latest).extracting(PriceResponse::symbol).containsExactly("BTC", "ETH", "SOL");
        assertThat(latest).extracting(PriceResponse::source).containsOnly(PriceSource.CACHED);
        assertThat(latest).extracting(PriceResponse::observedAt).containsOnly(now);
        assertThat(latest.get(0).price()).isEqualByComparingTo("46791.205");
    }

    private List<PriceUpdatedEvent> published() {
        return PublishedPrices.events(rabbitTemplate, jsonMapper);
    }
}
