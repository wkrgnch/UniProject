package ru.uniproject.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(access -> access
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers("/login", "/css/**", "/favicon.ico").permitAll()
                .requestMatchers("/", "/forbidden").authenticated()
                .requestMatchers("/student", "/student/**").hasAuthority("student")
                .requestMatchers("/supervisor", "/supervisor/**").hasAuthority("supervisor")
                .requestMatchers("/coordinator", "/coordinator/**").hasAuthority("coordinator")
                .requestMatchers("/customer", "/customer/**").hasAuthority("customer")
                .anyRequest().denyAll()
        );

        http.formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .defaultSuccessUrl("/", true)
                .failureUrl("/login?error")
        );

        http.logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
        );

        http.exceptionHandling(errors -> errors.accessDeniedPage("/forbidden"));
        return http.build();
    }
}
