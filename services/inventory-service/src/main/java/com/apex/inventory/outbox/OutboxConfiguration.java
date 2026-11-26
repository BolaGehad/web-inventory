package com.apex.inventory.outbox;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.lambda.LambdaClient;

import java.net.URI;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(OutboxSettings.class)
public class OutboxConfiguration {
    @Bean
    @ConditionalOnProperty(prefix = "apex.outbox", name = "enabled", havingValue = "true")
    LambdaClient lambdaClient(OutboxSettings settings) {
        var builder = LambdaClient.builder().region(Region.of(settings.region()));
        if (settings.endpoint() != null) {
            builder.endpointOverride(URI.create(settings.endpoint().toString()))
                    .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("local", "local")));
        }
        return builder.build();
    }
}
