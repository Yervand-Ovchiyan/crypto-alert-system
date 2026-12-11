package com.ovchiyan.cryptoalert.alert;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.context.WebApplicationContext;

/**
 * Every success and error code of the REST API in section 8, called through Spring MVC
 * without a real server. Errors must come back as ProblemDetail (application/problem+json).
 */
@SpringBootTest
@ActiveProfiles("test")
class AlertControllerTest {

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @Autowired
    AlertService alertService;

    @Autowired
    WebApplicationContext context;

    private MockMvcTester mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcTester.from(context);
        for (AlertResponse alert : alertService.listAlerts()) {
            alertService.deleteAlert(alert.id());
        }
    }

    @Test
    void createReturns201WithTheActiveRuleAndLocation() {
        assertThat(post("{ \"symbol\": \"BTC\", \"type\": \"PERCENT_DROP\", \"threshold\": 0.5 }"))
                .hasStatus(HttpStatus.CREATED)
                .hasHeader("Location", "/alerts/" + alertService.listAlerts().get(0).id())
                .bodyJson()
                .extractingPath("$.state").isEqualTo("ACTIVE");
    }

    @Test
    void createWithUnknownSymbolReturns400Problem() {
        assertProblem(post("{ \"symbol\": \"DOGE\", \"type\": \"PRICE_ABOVE\", \"threshold\": 1 }"),
                HttpStatus.BAD_REQUEST);
    }

    @Test
    void createWithUnknownTypeReturns400Problem() {
        assertProblem(post("{ \"symbol\": \"BTC\", \"type\": \"PRICE_SIDEWAYS\", \"threshold\": 1 }"),
                HttpStatus.BAD_REQUEST);
    }

    @Test
    void createWithThresholdOutOfRangeReturns400Problem() {
        assertProblem(post("{ \"symbol\": \"BTC\", \"type\": \"PERCENT_DROP\", \"threshold\": 150 }"),
                HttpStatus.BAD_REQUEST);
        assertProblem(post("{ \"symbol\": \"ETH\", \"type\": \"PRICE_BELOW\", \"threshold\": 0 }"),
                HttpStatus.BAD_REQUEST);
    }

    @Test
    void createWithBrokenJsonReturns400Problem() {
        assertProblem(post("{ \"symbol\": "), HttpStatus.BAD_REQUEST);
    }

    @Test
    void listReturns200WithEveryRule() {
        create("BTC", "PERCENT_DROP", "1");
        create("ETH", "PRICE_BELOW", "1400");

        assertThat(mvc.get().uri("/alerts"))
                .hasStatus(HttpStatus.OK)
                .bodyJson()
                .extractingPath("$.length()").isEqualTo(2);
    }

    @Test
    void getReturns200WithTheRule() {
        long id = create("SOL", "PRICE_ABOVE", "60");

        assertThat(mvc.get().uri("/alerts/{id}", id))
                .hasStatus(HttpStatus.OK)
                .bodyJson()
                .extractingPath("$.symbol").isEqualTo("SOL");
    }

    @Test
    void getUnknownIdReturns404Problem() {
        assertProblem(mvc.get().uri("/alerts/999999"), HttpStatus.NOT_FOUND);
    }

    @Test
    void deleteReturns204ThenGetReturns404() {
        long id = create("SOL", "PRICE_ABOVE", "60");

        assertThat(mvc.delete().uri("/alerts/{id}", id)).hasStatus(HttpStatus.NO_CONTENT);
        assertProblem(mvc.get().uri("/alerts/{id}", id), HttpStatus.NOT_FOUND);
    }

    @Test
    void deleteUnknownIdReturns404Problem() {
        assertProblem(mvc.delete().uri("/alerts/999999"), HttpStatus.NOT_FOUND);
    }

    @Test
    void snoozeReturns200WithSnoozedRule() {
        long id = create("SOL", "PRICE_ABOVE", "60");

        assertThat(mvc.post().uri("/alerts/{id}/snooze?minutes=10", id))
                .hasStatus(HttpStatus.OK)
                .bodyJson()
                .extractingPath("$.state").isEqualTo("SNOOZED");
    }

    @Test
    void snoozeWithMinutesOutOfRangeReturns400Problem() {
        long id = create("SOL", "PRICE_ABOVE", "60");

        assertProblem(mvc.post().uri("/alerts/{id}/snooze?minutes=0", id), HttpStatus.BAD_REQUEST);
        assertProblem(mvc.post().uri("/alerts/{id}/snooze?minutes=1441", id), HttpStatus.BAD_REQUEST);
    }

    @Test
    void snoozeWithoutMinutesReturns400Problem() {
        long id = create("SOL", "PRICE_ABOVE", "60");

        assertProblem(mvc.post().uri("/alerts/{id}/snooze", id), HttpStatus.BAD_REQUEST);
    }

    @Test
    void snoozeUnknownIdReturns404Problem() {
        assertProblem(mvc.post().uri("/alerts/999999/snooze?minutes=10"), HttpStatus.NOT_FOUND);
    }

    @Test
    void snoozeSnoozedRuleReturns409Problem() {
        long id = create("SOL", "PRICE_ABOVE", "60");
        alertService.snooze(id, 10);

        assertProblem(mvc.post().uri("/alerts/{id}/snooze?minutes=10", id), HttpStatus.CONFLICT);
    }

    @Test
    void rearmSnoozedRuleReturns200WithActiveRule() {
        long id = create("SOL", "PRICE_ABOVE", "60");
        alertService.snooze(id, 10);

        assertThat(mvc.post().uri("/alerts/{id}/rearm", id))
                .hasStatus(HttpStatus.OK)
                .bodyJson()
                .extractingPath("$.state").isEqualTo("ACTIVE");
    }

    @Test
    void rearmActiveRuleReturns409Problem() {
        long id = create("SOL", "PRICE_ABOVE", "60");

        assertProblem(mvc.post().uri("/alerts/{id}/rearm", id), HttpStatus.CONFLICT);
    }

    @Test
    void rearmUnknownIdReturns404Problem() {
        assertProblem(mvc.post().uri("/alerts/999999/rearm"), HttpStatus.NOT_FOUND);
    }

    private MockMvcTester.MockMvcRequestBuilder post(String json) {
        return mvc.post().uri("/alerts").contentType(MediaType.APPLICATION_JSON).content(json);
    }

    private long create(String symbol, String type, String threshold) {
        return alertService.createAlert(new CreateAlertRequest(symbol, type, new BigDecimal(threshold))).id();
    }

    private void assertProblem(MockMvcTester.MockMvcRequestBuilder request, HttpStatus status) {
        assertThat(request)
                .hasStatus(status)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson()
                .extractingPath("$.status").isEqualTo(status.value());
    }
}
