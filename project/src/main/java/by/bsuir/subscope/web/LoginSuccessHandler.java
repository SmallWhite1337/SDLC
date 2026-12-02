package by.bsuir.subscope.web;

import java.io.IOException;

import by.bsuir.subscope.account.LoginAttemptService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

/**
 * Обработчик успешной аутентификации пользователя (UC-02, UC-15, ADR-0006).
 *
 * <p>Сбрасывает счётчик неудачных попыток входа, фиксирует событие в журнале и
 * перенаправляет пользователя на экран «Обзор» ({@code /dashboard}).
 */
@Component
public class LoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final LoginAttemptService attemptService;

    public LoginSuccessHandler(LoginAttemptService attemptService) {
        this.attemptService = attemptService;
        setDefaultTargetUrl("/dashboard");
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {
        attemptService.recordSuccess(authentication.getName(), request.getRemoteAddr());
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
