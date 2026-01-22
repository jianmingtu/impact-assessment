package com.example.vacation.config;

import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * General application configuration class used to define and register
 * Spring Beans that are not automatically picked up by component scanning.
 */
@Configuration
public class AppConfig {

    /**
     * Registers ModelMapper as a Spring Bean.
     * ModelMapper is used throughout the service layer to handle object-to-object
     * mapping (e.g., converting Entity objects to DTOs and vice versa).
     * * @return a new instance of ModelMapper
     */
    @Bean
    public ModelMapper modelMapper(){
        return new ModelMapper();
    }
}