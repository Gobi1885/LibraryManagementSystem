package com.wyntrix.library.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.server.Ssl;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.servlet.server.ConfigurableServletWebServerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Optional HTTPS. When LIBRARY_SSL_KEYSTORE points to a PKCS12 keystore file,
 * the built-in server speaks HTTPS on the normal port. The keystore password
 * comes from LIBRARY_SSL_PASSWORD and the key alias (optional) from
 * LIBRARY_SSL_KEY_ALIAS. Without the keystore the app stays on plain HTTP.
 */
@Configuration
public class TlsConfig {

    @Bean
    WebServerFactoryCustomizer<ConfigurableServletWebServerFactory> tlsCustomizer(
            @Value("${LIBRARY_SSL_KEYSTORE:}") String keyStore,
            @Value("${LIBRARY_SSL_PASSWORD:}") String keyStorePassword,
            @Value("${LIBRARY_SSL_KEY_ALIAS:}") String keyAlias) {
        return factory -> {
            if (keyStore.isBlank()) {
                return;
            }
            Ssl ssl = new Ssl();
            ssl.setEnabled(true);
            ssl.setKeyStore(keyStore);
            ssl.setKeyStorePassword(keyStorePassword);
            ssl.setKeyStoreType("PKCS12");
            if (!keyAlias.isBlank()) {
                ssl.setKeyAlias(keyAlias);
            }
            factory.setSsl(ssl);
        };
    }
}
