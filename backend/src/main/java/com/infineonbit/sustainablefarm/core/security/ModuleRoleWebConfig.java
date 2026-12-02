package com.infineonbit.sustainablefarm.core.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Registers {@link ModuleRoleInterceptor} on the API. */
@Configuration
@RequiredArgsConstructor
public class ModuleRoleWebConfig implements WebMvcConfigurer {

    private final ModuleRoleInterceptor moduleRoleInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(moduleRoleInterceptor).addPathPatterns("/api/**");
    }
}
