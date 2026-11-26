package com.apex.inventory.notification.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.apex.inventory.notification.config.NotificationRuntime;

import java.util.Map;

public class StockAlertEventHandler implements RequestHandler<Map<String, Object>, Map<String, Object>> {
    @Override
    public Map<String, Object> handleRequest(Map<String, Object> event, Context context) {
        int created = NotificationRuntime.events().process(event);
        return Map.of("eventId", String.valueOf(event.get("eventId")), "notificationsCreated", created);
    }
}
