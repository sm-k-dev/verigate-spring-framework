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

import java.time.Clock;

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

    /**
     * API Key 발급, 만료 여부 판단 및 화면 표시에서 사용할 공통 시계.
     * 기존 서버 기본 시간대를 유지하고 테스트에서는 고정 시계로 교체할 수 있도록 한다.
     */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
