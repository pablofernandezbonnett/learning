package dev.learning.backend.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

@ActiveProfiles("local")
@Import(InventoryStockIT.DatabaseConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class InventoryStockIT {

    @LocalServerPort
    private int port;

    @Test
    void returnsStockFromPostgreSql() throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpResponse<String> response = get(client, "SKU-001");

            assertThat(response.statusCode()).isEqualTo(200);
            ObjectMapper json = new ObjectMapper();
            assertThat(json.readTree(response.body()))
                    .isEqualTo(json.readTree("""
                            {"sku":"SKU-001","available":5}
                            """));
        }
    }

    @Test
    void distinguishesZeroStockFromAnUnknownSku() throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpResponse<String> zeroStock = get(client, "SKU-002");
            HttpResponse<String> missing = get(client, "SKU-UNKNOWN");

            assertThat(zeroStock.statusCode()).isEqualTo(200);
            assertThat(new ObjectMapper().readTree(zeroStock.body()).path("available").asInt(-1)).isZero();
            assertThat(missing.statusCode()).isEqualTo(404);
        }
    }

    private HttpResponse<String> get(HttpClient client, String sku) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/inventory/" + sku))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class DatabaseConfiguration {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:17.12");
        }
    }
}
