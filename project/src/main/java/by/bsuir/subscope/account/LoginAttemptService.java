package by.bsuir.subscope.account;

import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Сервис учёта попыток входа и временной блокировки учётных записей (UC-02, UC-14, REQ-SEC-001, ADR-0006).
 *
 * <p>После {@link #MAX_FAILED_ATTEMPTS} неудачных попыток подряд вход блокируется на
 * {@link #LOCK_MINUTES} минут; успешный вход сбрасывает счётчик ошибок.
 */
@Service
public class LoginAttemptService {

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final int LOCK_MINUTES = 15;

    private final AppUserRepository userRepository;
    private final AuthAuditLogger auditLogger;
    private final Clock clock;

    public LoginAttemptService(AppUserRepository userRepository, AuthAuditLogger auditLogger, Clock clock) {
        this.userRepository = userRepository;
        this.auditLogger = auditLogger;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public boolean isTemporarilyLocked(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        Instant now = clock.instant();
        return userRepository.findByEmailIgnoreCase(email.trim())
                .map(user -> user.isLockedAt(now))
                .orElse(false);
    }

    /**
     * Фиксирует неудачную попытку входа и возвращает {@code true}, если достигнут порог блокировки.
     */
    @Transactional
    public boolean recordFailure(String email, String remoteAddr) {
        if (email == null || email.isBlank()) {
            auditLogger.logFailure(email, "EMPTY_EMAIL", remoteAddr);
            return false;
        }
        Instant now = clock.instant();
        return userRepository.findByEmailIgnoreCase(email.trim()).map(user -> {
            if (user.isBlocked()) {
                auditLogger.logFailure(user.getEmail(), "ADMIN_BLOCKED", remoteAddr);
                return false;
            }
            if (user.isLockedAt(now)) {
                auditLogger.logFailure(user.getEmail(), "TEMPORARILY_LOCKED", remoteAddr);
                return true;
            }
            boolean lockedNow = user.recordFailedLogin(now, MAX_FAILED_ATTEMPTS, LOCK_MINUTES);
            userRepository.save(user);
            if (lockedNow) {
                auditLogger.logLockout(user.getEmail(), user.getLockedUntil(), remoteAddr);
            } else {
                auditLogger.logFailure(user.getEmail(), "BAD_CREDENTIALS", remoteAddr);
            }
            return lockedNow;
        }).orElseGet(() -> {
            auditLogger.logFailure(email, "UNKNOWN_EMAIL", remoteAddr);
            return false;
        });
    }

    @Transactional
    public void recordSuccess(String email, String remoteAddr) {
        if (email == null || email.isBlank()) {
            return;
        }
        userRepository.findByEmailIgnoreCase(email.trim()).ifPresent(user -> {
            if (user.getFailedLogins() > 0 || user.getLockedUntil() != null) {
                user.resetFailedLogins();
                userRepository.save(user);
            }
        });
        auditLogger.logSuccess(email, remoteAddr);
    }
}
