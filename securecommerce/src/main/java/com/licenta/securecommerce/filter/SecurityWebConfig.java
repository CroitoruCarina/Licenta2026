package com.licenta.securecommerce.filter;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration //o clasa de configurare care se citeste la pornire
public class SecurityWebConfig implements WebMvcConfigurer { //implementeaza interfata WebMvcConfigurer

    @Autowired //aplicarea principiului injectarii de dependente, Spring va injecta o instanta a clasei SecurityInterceptor
    private SecurityInterceptor securityInterceptor; //campul in care spring injecteaza beanul SecurityInterceptor

    @Override
    public void addInterceptors(InterceptorRegistry registry) { //void - metoda nu intoarce nimic, doar face o actiune
        registry.addInterceptor(securityInterceptor).addPathPatterns("/**");
        //se activeaza waf-ul pe toate rutele
        //no usages pt ca nu eu o chem, Spring o face
    }
}