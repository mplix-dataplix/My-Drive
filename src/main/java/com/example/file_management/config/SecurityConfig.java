package com.example.file_management.config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration //security rules
public class SecurityConfig {

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http.authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/",
                    "/register",
                    "/login",
                    "/logout",
                    "/dashboard",
                    "/upload",
                    "/files",
                    "/download/**",
                    "/delete/**",
                    "/upload-multiple",
                    "/upload-folder",
                    "/download-folder/**",
                    "/delete-folder/**",
                    "/api/upload",
                    "/profile/password",
                    "/share/folder/**",
                    "/shared/**",
                    "/share/**",
                    "/profile",
                    "/css/**",
                    "/js/**",
                    "/error"
                ).permitAll()
                .anyRequest().authenticated()
            )
            .formLogin(form->form.disable())
            .httpBasic(basic->basic.disable());

        return http.build();
    }
}
