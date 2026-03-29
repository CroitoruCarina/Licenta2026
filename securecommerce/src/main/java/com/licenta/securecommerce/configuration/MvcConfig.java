package com.licenta.securecommerce.configuration;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration //marcheaza aceasta clasa ca fiind o clasa de configurare pentru Spring, care va fi preluata la pornirea aplicatiei
public class MvcConfig implements WebMvcConfigurer //interfata care permite personalizarea config. Spring MVC
{
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) //metoda care configura cum sa serveasca fisiere statice (imagini)
    {
        Path uploadDir = Paths.get("./src/main/resources/static/productImages"); //locul unde sunt stocate imaginile produselor pe disc
        String uploadPath = uploadDir.toFile().getAbsolutePath(); //converteste calea relativa in calea absoluta completa pe sistemul de fisiere

        registry.addResourceHandler("/productImages/**") //orice URL care incepe cu ... va fi tratat ca cerere de resursa statica
                .addResourceLocations("file:/" + uploadPath + "/"); //mapeaza acele URL uri la locatia fizica reala pe disc
    }
}

// atunci cand AI-ul genereaza o imagine pe un tricou si o salveaza in "productImages"
// acest cod este cel care permite clientului sa vada rezultatul instantaneu pe site.