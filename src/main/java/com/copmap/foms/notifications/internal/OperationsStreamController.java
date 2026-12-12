package com.copmap.foms.notifications.internal;

import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/stream")
class OperationsStreamController {

    private final RedisMessageListenerContainer listenerContainer;

    OperationsStreamController(RedisMessageListenerContainer listenerContainer) {
        this.listenerContainer = listenerContainer;
    }

    @GetMapping(value = "/operations", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("hasAnyRole('OPERATIONS_MANAGER', 'REGIONAL_SUPERVISOR', 'SYSTEM_ADMIN')")
    SseEmitter streamOperations(@RequestParam UUID zoneId) {
        SseEmitter emitter = new SseEmitter(0L);
        ChannelTopic topic = new ChannelTopic("ops:events:" + zoneId);

        MessageListener listener = (message, pattern) -> {
            try {
                String data = new String(message.getBody(), StandardCharsets.UTF_8);
                emitter.send(SseEmitter.event().name("ops-event").data(data));
            } catch (IOException ex) {
                emitter.completeWithError(ex);
            }
        };

        listenerContainer.addMessageListener(listener, topic);

        Runnable cleanup = () -> listenerContainer.removeMessageListener(listener, topic);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(ex -> cleanup.run());

        try {
            emitter.send(SseEmitter.event().name("connected").data("Subscribed to zone " + zoneId));
        } catch (IOException ex) {
            cleanup.run();
            emitter.completeWithError(ex);
        }

        return emitter;
    }
}
