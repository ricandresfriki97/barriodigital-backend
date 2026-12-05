package cl.duoc.barriodigital.bff.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Value("${app.services.requests-url}")
    private String requestsServiceUrl;

    @Value("${app.services.catalog-url}")
    private String catalogServiceUrl;

    @Value("${app.services.consumer-url}")
    private String consumerServiceUrl;

    @Bean
    public WebClient requestsWebClient() {
        return WebClient.builder().baseUrl(requestsServiceUrl).build();
    }

    @Bean
    public WebClient catalogWebClient() {
        return WebClient.builder().baseUrl(catalogServiceUrl).build();
    }

    @Bean
    public WebClient consumerWebClient() {
        return WebClient.builder().baseUrl(consumerServiceUrl).build();
    }
}
