package com.ovchiyan.cryptoalert.alert;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Checks that the Spring context starts with the test profile and no broker. */
@SpringBootTest
@ActiveProfiles("test")
class AlertServiceApplicationTest {

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @Test
    void contextLoads() {
    }
}
