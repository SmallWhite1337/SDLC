package by.bsuir.subscope.web;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import by.bsuir.subscope.account.LoginAttemptService;
import by.bsuir.subscope.account.SubScopeUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(LoginController.class)
@Import({SecurityConfig.class, LoginFailureHandler.class, LoginSuccessHandler.class})
class LoginSecurityWebTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private SubScopeUserDetailsService userDetailsService;

    @MockitoBean
    private LoginAttemptService loginAttemptService;

    @Test
    void loginPageIsAccessibleWithoutAuth() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Вход в SubScope")));
    }

    @Test
    void protectedRouteRedirectsAnonymousUserToLogin() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/login"));
    }

    @Test
    void loginPostWithoutCsrfIsRejectedWithForbidden() throws Exception {
        mockMvc.perform(post("/login")
                        .param("email", "user@example.com")
                        .param("password", "secret123"))
                .andExpect(status().isForbidden());
    }

    @Test
    void validCredentialsAuthenticateAndResetFailedCounter() throws Exception {
        String encoded = passwordEncoder.encode("SecretPass123!");
        when(userDetailsService.loadUserByUsername("user@example.com"))
                .thenReturn(User.withUsername("user@example.com").password(encoded).roles("USER").build());

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "user@example.com")
                        .param("password", "SecretPass123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));

        verify(loginAttemptService).recordSuccess(eq("user@example.com"), anyString());
    }

    @Test
    void invalidPasswordTriggersFailureHandlerAndRedirectsWithError() throws Exception {
        String encoded = passwordEncoder.encode("SecretPass123!");
        when(userDetailsService.loadUserByUsername("user@example.com"))
                .thenReturn(User.withUsername("user@example.com").password(encoded).roles("USER").build());
        when(loginAttemptService.recordFailure(eq("user@example.com"), anyString())).thenReturn(false);

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "user@example.com")
                        .param("password", "wrong"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));

        verify(loginAttemptService).recordFailure(eq("user@example.com"), anyString());
    }

    @Test
    void fifthFailureRedirectsToLockedBanner() throws Exception {
        String encoded = passwordEncoder.encode("SecretPass123!");
        when(userDetailsService.loadUserByUsername("user@example.com"))
                .thenReturn(User.withUsername("user@example.com").password(encoded).roles("USER").build());
        when(loginAttemptService.recordFailure(eq("user@example.com"), anyString())).thenReturn(true);

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "user@example.com")
                        .param("password", "wrong"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?locked"));
    }

    @Test
    void regularUserGetsForbiddenOnAdminRoute() throws Exception {
        mockMvc.perform(get("/admin/categories").with(user("user@example.com").roles("USER")))
                .andExpect(status().isForbidden());
    }
}
