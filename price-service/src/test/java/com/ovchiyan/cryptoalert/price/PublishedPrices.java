package com.ovchiyan.cryptoalert.price;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;

import com.ovchiyan.cryptoalert.common.MessagingNames;
import com.ovchiyan.cryptoalert.common.event.PriceUpdatedEvent;
import java.util.List;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Reads back the price events that were sent to the mocked RabbitTemplate, in order. */
final class PublishedPrices {

    private PublishedPrices() {
    }

    static List<PriceUpdatedEvent> events(RabbitTemplate rabbitTemplate, JsonMapper jsonMapper) {
        ArgumentCaptor<Message> messages = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate, atLeast(0)).send(eq(MessagingNames.PRICES_EXCHANGE), anyString(), messages.capture());
        return messages.getAllValues().stream()
                .map(message -> jsonMapper.readValue(message.getBody(), PriceUpdatedEvent.class))
                .toList();
    }

    static List<String> routingKeys(RabbitTemplate rabbitTemplate) {
        ArgumentCaptor<String> keys = ArgumentCaptor.forClass(String.class);
        verify(rabbitTemplate, atLeast(0)).send(eq(MessagingNames.PRICES_EXCHANGE), keys.capture(),
                any(Message.class));
        return keys.getAllValues();
    }
}
