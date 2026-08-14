package com.ranjan.dochelp.config;

import com.ranjan.dochelp.role.entity.Role;
import com.ranjan.dochelp.role.repo.RoleRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@RequiredArgsConstructor
@Configuration
public class DataInitializer {

    private final RoleRepo roleRepository;

    @Bean
    CommandLineRunner initRoles() {
        return args -> {

            if (roleRepository.findByName("ADMIN").isEmpty()) {
                roleRepository.save(new Role(null, "ADMIN"));
            }

            if (roleRepository.findByName("DOCTOR").isEmpty()) {
                roleRepository.save(new Role(null, "DOCTOR"));
            }

            if (roleRepository.findByName("PATIENT").isEmpty()) {
                roleRepository.save(new Role(null, "PATIENT"));
            }
        };
    }
}
