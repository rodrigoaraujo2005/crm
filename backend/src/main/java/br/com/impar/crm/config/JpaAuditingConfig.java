package br.com.impar.crm.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Habilita o preenchimento automático de {@code createdAt} e {@code updatedAt}.
 *
 * <p>Fica numa configuração própria, e não na classe principal: {@code @EnableJpaAuditing} registra
 * um bean que exige {@code EntityManagerFactory}, e uma fatia {@code @WebMvcTest} — que não sobe
 * JPA — falharia ao carregar o contexto se a anotação estivesse na classe da aplicação.
 */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {}
