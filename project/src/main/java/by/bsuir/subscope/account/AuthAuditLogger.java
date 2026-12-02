package by.bsuir.subscope.account;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Служба журналирования событий аутентификации (UC-15, REQ-OBS-001, SYS-NF-05).
 *
 * <p>Записывает успешный вход, неудачную попытку, временную блокировку и отказ
 * заблокированной записи в журнал Logback. Пароли и CSRF-токены никогда не логируются.
 */
@Component
public class AuthAuditLogger {

    private final Logger logger;

    public AuthAuditLogger() {
        this(LoggerFactory.getLogger(AuthAuditLogger.class));
    }

    AuthAuditLogger(Logger logger) {
        this.logger = logger;
    }

    public void logSuccess(String email, String remoteAddr) {
        logger.info("AUTH_SUCCESS email={} ip={}", mask(email), safe(remoteAddr));
    }

    public void logFailure(String email, String reason, String remoteAddr) {
        logger.warn("AUTH_FAILURE email={} reason={} ip={}", mask(email), safe(reason), safe(remoteAddr));
    }

    public void logLockout(String email, Instant lockedUntil, String remoteAddr) {
        logger.warn("AUTH_LOCKOUT email={} lockedUntil={} ip={}", mask(email), lockedUntil, safe(remoteAddr));
    }

    private static String mask(String email) {
        return (email == null || email.isBlank()) ? "<empty>" : email.trim().toLowerCase();
    }

    private static String safe(String value) {
        return (value == null || value.isBlank()) ? "-" : value;
    }
}
