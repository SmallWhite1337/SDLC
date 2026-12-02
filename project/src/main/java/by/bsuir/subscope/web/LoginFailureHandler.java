package by.bsuir.subscope.web;

import java.io.IOException;

import by.bsuir.subscope.account.LoginAttemptService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

/**
 * Обработчик неудачных попыток входа в SubScope (UC-02, UC-14, REQ-SEC-001, ADR-0006).
 *
 * <p>Регистрирует ошибку через {@link LoginAttemptService} и перенаправляет на страницу входа
 * с безопасным параметром ошибки, не раскрывающим существование учётной записи.
 */
@Component
public class LoginFailureHandler extends SimpleUrlAuthenticationFailureHandler {

    private final LoginAttemptService attemptService;

    public LoginFailureHandler(LoginAttemptService attemptService) {
        super("/login?error");
        this.attemptService = attemptService;
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException, ServletException {
        String email = request.getParameter("email");
        String remoteAddr = request.getRemoteAddr();

        if (exception instanceof DisabledException) {
            attemptService.recordFailure(email, remoteAddr);
            setDefaultFailureUrl("/login?blocked");
        } else if (exception instanceof LockedException) {
            attemptService.recordFailure(email, remoteAddr);
            setDefaultFailureUrl("/login?locked");
        } else {
            boolean lockedNow = attemptService.recordFailure(email, remoteAddr);
            setDefaultFailureUrl(lockedNow ? "/login?locked" : "/login?error");
        }

        super.onAuthenticationFailure(request, response, exception);
    }
}
