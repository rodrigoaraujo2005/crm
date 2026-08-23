package br.com.impar.crm.support;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

/**
 * Marca um teste de integração que sobe a aplicação inteira contra um PostgreSQL real em container.
 *
 * <p>Um banco em memória não serviria: as {@code CHECK} constraints, os índices funcionais
 * {@code LOWER(...)} e as próprias migrations Flyway são específicos do PostgreSQL, e é exatamente
 * isso que precisa ser validado (ADR-09).
 *
 * <p>O container é reaproveitado entre as classes de teste — ver {@link PostgresTestContainer} —,
 * então o custo de subida é pago uma vez por execução da suíte.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ContextConfiguration(initializers = PostgresTestContainer.Initializer.class)
public @interface PostgresIntegrationTest {}
