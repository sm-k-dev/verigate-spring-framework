package io.verigate.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;

/**
 * ROOT application context (loaded by ContextLoaderListener).
 *
 * <p>Holds everything that is not web-tier: services, MyBatis mappers, DataSource/TX, and Spring Security.
 * Controllers and {@code @ControllerAdvice} are deliberately excluded — they live in the DispatcherServlet's
 * child context ({@link WebMvcConfig}). Scanning them here too would create two copies of every controller,
 * the classic root/servlet context bean-scope conflict.
 */
@Configuration
@PropertySource(value = {"classpath:application.properties", "classpath:application-local.properties"},
        ignoreResourceNotFound = true, encoding = "UTF-8")
@ComponentScan(
        basePackages = "io.verigate",
        excludeFilters = {
                @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = {Controller.class, ControllerAdvice.class}),
                @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = Configuration.class)
        })
@Import({PersistenceConfig.class, SecurityConfig.class})
public class RootConfig {

    /** Resolves ${...} placeholders in @Value — Spring Boot registers this for you. */
    @Bean
    public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
        return new PropertySourcesPlaceholderConfigurer();
    }
}
