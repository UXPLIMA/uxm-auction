package com.uxplima.auction.adapter.outbound.notice;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@FunctionalInterface
public interface Post {

    void to(String url, String json);

    static Post overHttp(Duration timeout, System.Logger logger) {
        HttpClient client = HttpClient.newBuilder().connectTimeout(timeout).build();
        return (url, json) -> {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();
            try {
                HttpResponse<Void> answer = client.send(request, HttpResponse.BodyHandlers.discarding());
                if (answer.statusCode() >= 400) {
                    logger.log(
                            System.Logger.Level.WARNING,
                            "The webhook answered " + answer.statusCode() + ". Check webhook.url in config.conf.");
                }
            } catch (InterruptedException stopped) {
                Thread.currentThread().interrupt();
            } catch (RuntimeException | java.io.IOException failed) {
                logger.log(System.Logger.Level.WARNING, "A notice did not reach the webhook.", failed);
            }
        };
    }
}
