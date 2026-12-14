package com.duoc.seguridadcalidad;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
public class FrontendApplication {

    public static void main(String[] args) {
        SpringApplication.run(FrontendApplication.class, args);
    }

    /**
     * Cliente HTTP para llamar a la capa backend. Se declara como bean para
     * inyectarlo en las clases que lo usan: así las pruebas unitarias pueden
     * reemplazarlo por un mock y no necesitan el backend real.
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
