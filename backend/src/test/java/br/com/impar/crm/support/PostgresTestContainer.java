package br.com.impar.crm.support;

import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Container PostgreSQL único, compartilhado por toda a suíte.
 *
 * <p>É um {@code static} iniciado uma vez e deliberadamente nunca parado: o Ryuk do Testcontainers
 * remove o container ao fim da JVM. Subir um Postgres por classe de teste multiplicaria o tempo da
 * suíte sem ganho de isolamento — cada teste já limpa o que cria.
 */
public final class PostgresTestContainer {

    private static final PostgreSQLContainer<?> CONTAINER =
        new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("crm_test")
            .withUsername("crm_test")
            .withPassword("crm_test")
            .withReuse(false);

    static {
        CONTAINER.start();
    }

    private PostgresTestContainer() {}

    /** Aponta o datasource do contexto de teste para o container antes do Spring subir. */
    public static class Initializer
        implements ApplicationContextInitializer<ConfigurableApplicationContext> {

        @Override
        public void initialize(ConfigurableApplicationContext context) {
            TestPropertyValues.of(
                    "spring.datasource.url=" + CONTAINER.getJdbcUrl(),
                    "spring.datasource.username=" + CONTAINER.getUsername(),
                    "spring.datasource.password=" + CONTAINER.getPassword())
                .applyTo(context.getEnvironment());
        }
    }
}
