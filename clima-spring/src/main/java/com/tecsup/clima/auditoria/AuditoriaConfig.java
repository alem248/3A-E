package com.tecsup.clima.auditoria;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/** Registra el filtro de auditoria despues de la cadena de Spring Security. */
@Configuration
public class AuditoriaConfig {

    @Bean
    public FilterRegistrationBean<AuditoriaAdminFilter> filtroAuditoriaAdmin(AuditoriaAdminRepository repository) {
        FilterRegistrationBean<AuditoriaAdminFilter> registro =
            new FilterRegistrationBean<>(new AuditoriaAdminFilter(repository));
        registro.addUrlPatterns("/api/*");
        // Spring Security se registra con orden -100; este filtro va despues para ver al actor.
        registro.setOrder(Ordered.LOWEST_PRECEDENCE - 10);
        return registro;
    }
}
