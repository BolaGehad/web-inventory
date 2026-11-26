package com.apex.inventory.outbox;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.lambda.LambdaClient;
import software.amazon.awssdk.services.lambda.model.InvocationType;
import software.amazon.awssdk.services.lambda.model.InvokeRequest;

@Component
@ConditionalOnProperty(prefix = "apex.outbox", name = "enabled", havingValue = "true")
public class AwsLambdaEventInvoker implements LambdaEventInvoker {
    private final LambdaClient client;
    private final OutboxSettings settings;

    public AwsLambdaEventInvoker(LambdaClient client, OutboxSettings settings) {
        this.client = client;
        this.settings = settings;
    }

    @Override
    public void invoke(String payload) {
        var response = client.invoke(InvokeRequest.builder()
                .functionName(settings.functionName())
                .invocationType(InvocationType.EVENT)
                .payload(SdkBytes.fromUtf8String(payload))
                .build());
        if (response.statusCode() != 202) throw new IllegalStateException("Lambda did not accept asynchronous event");
    }
}
