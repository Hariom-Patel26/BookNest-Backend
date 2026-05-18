package com.booknest.book.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.elasticsearch.client.ClientConfiguration;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchConfiguration;
import org.springframework.data.elasticsearch.repository.config.EnableElasticsearchRepositories;

/**
 * Configures the Spring Data Elasticsearch client.
 *
 * Connects to Elasticsearch at the URI defined in application.yml.
 * Supports optional basic auth (X-Pack security) via username/password.
 *
 * Scan only the 'search' sub-package for ES repositories to avoid
 * conflicts with JPA repositories in the same module.
 */
@Configuration
@EnableElasticsearchRepositories(basePackages = "com.booknest.book.search")
public class ElasticsearchConfig extends ElasticsearchConfiguration {

    @Value("${elasticsearch.host:localhost}")
    private String host;

    @Value("${elasticsearch.port:9200}")
    private int port;

    @Value("${elasticsearch.username:}")
    private String username;

    @Value("${elasticsearch.password:}")
    private String password;

    @Value("${elasticsearch.use-ssl:false}")
    private boolean useSsl;

    @Override
    public ClientConfiguration clientConfiguration() {
        ClientConfiguration.MaybeSecureClientConfigurationBuilder builder =
            ClientConfiguration.builder()
                .connectedTo(host + ":" + port);

        if (useSsl) {
            builder.usingSsl();
        }

        if (username != null && !username.isBlank()) {
            builder.withBasicAuth(username, password);
        }

        return builder.build();
    }
}
