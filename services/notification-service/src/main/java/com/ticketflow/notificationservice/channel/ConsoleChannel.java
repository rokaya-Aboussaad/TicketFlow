package com.ticketflow.notificationservice.channel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ConsoleChannel implements NotificationChannel {

    private static final Logger log = LoggerFactory.getLogger(ConsoleChannel.class);

    @Override
    public String name() {
        return "CONSOLE";
    }

    @Override
    public void send(Long customerId, String message) {
        log.info("[NOTIFICATION DEMO] customerId={} : {}", customerId, message);
    }
}
