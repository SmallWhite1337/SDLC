package by.bsuir.subscope.web;

import by.bsuir.subscope.account.SubScopeUserDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Конфигурация сеансовой аутентификации и разграничения прав Spring Security (ADR-0006, SYS-NF-02).
 *
 * <p>Включает форму входа {@code /login} с CSRF-защитой, хеширование паролей BCrypt (cost 10),
 * реестр сеансов для принудительного завершения при смене пароля (REQ-FUNC-021) и
 * ограничение маршрутов {@code /admin/**} для роли {@code ADMIN}.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final int BCRYPT_COST = 10;

    private final SubScopeUserDetailsService userDetailsService;
    private final LoginFailureHandler failureHandler;
    private final LoginSuccessHandler successHandler;

    public SecurityConfig(
            SubScopeUserDetailsService userDetailsService,
            LoginFailureHandler failureHandler,
            LoginSuccessHandler successHandler
    ) {
        this.userDetailsService = userDetailsService;
        this.failureHandler = failureHandler;
        this.successHandler = successHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .userDetailsService(userDetailsService)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/register", "/password-reset/**", "/css/**", "/js/**").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .successHandler(successHandler)
                        .failureHandler(failureHandler)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                )
                .sessionManagement(session -> session
                        .maximumSessions(-1)
                        .sessionRegistry(sessionRegistry())
                );
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(BCRYPT_COST);
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }
}
