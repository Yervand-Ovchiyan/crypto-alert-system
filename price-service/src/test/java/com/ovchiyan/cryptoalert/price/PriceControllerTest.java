package com.ovchiyan.cryptoalert.price;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.context.WebApplicationContext;

/** The two read endpoints, called through Spring MVC without a real server. */
@SpringBootTest(properties = "price.source=sample")
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PriceControllerTest {

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @Autowired
    PriceService priceService;

    @Autowired
    WebApplicationContext context;

    private MockMvcTester mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcTester.from(context);
    }

    @Test
    void latestReturnsOnePricePerCoin() {
        priceService.pollOnce();

        assertThat(mvc.get().uri("/prices/latest"))
                .hasStatus(HttpStatus.OK)
                .bodyJson()
                .extractingPath("$[*].symbol").asArray().containsExactly("BTC", "ETH", "SOL");
    }

    @Test
    void latestShowsTheSourceLabel() {
        priceService.pollOnce();

        assertThat(mvc.get().uri("/prices/latest"))
                .bodyJson()
                .extractingPath("$[0].source").isEqualTo("SAMPLE");
    }

    @Test
    void historyDefaultsTo60MinutesAndAcceptsLowerCase() {
        priceService.pollOnce();
        priceService.pollOnce();

        assertThat(mvc.get().uri("/prices/btc/history"))
                .hasStatus(HttpStatus.OK)
                .bodyJson()
                .extractingPath("$.length()").isEqualTo(2);
    }

    @Test
    void latestIsEmptyBeforeTheFirstPoll() {
        assertThat(mvc.get().uri("/prices/latest"))
                .hasStatus(HttpStatus.OK)
                .bodyJson()
                .isEqualTo("[]");
    }
}
