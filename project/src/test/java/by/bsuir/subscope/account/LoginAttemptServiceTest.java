package by.bsuir.subscope.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-02T12:00:00Z");

    private AppUserRepository repository;
    private AuthAuditLogger auditLogger;
    private LoginAttemptService service;

    @BeforeEach
    void setUp() {
        repository = mock(AppUserRepository.class);
        auditLogger = mock(AuthAuditLogger.class);
        Clock fixedClock = Clock.fixed(NOW, ZoneId.of("Europe/Minsk"));
        service = new LoginAttemptService(repository, auditLogger, fixedClock);
    }

    @Test
    void locksAndLogsLockoutOnFifthFailedAttempt() {
        AppUser user = new AppUser("alice@example.com", "$2a$10$hash", UserRole.USER, NOW);
        for (int i = 0; i < 4; i++) {
            user.recordFailedLogin(NOW.minusSeconds(60), 5, 15);
        }
        when(repository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));

        boolean locked = service.recordFailure("alice@example.com", "127.0.0.1");

        assertThat(locked).isTrue();
        assertThat(user.getLockedUntil()).isEqualTo(NOW.plus(15, ChronoUnit.MINUTES));
        verify(repository).save(user);
        verify(auditLogger).logLockout("alice@example.com", NOW.plus(15, ChronoUnit.MINUTES), "127.0.0.1");
    }

    @Test
    void resetsCounterAndLogsSuccess() {
        AppUser user = new AppUser("alice@example.com", "$2a$10$hash", UserRole.USER, NOW);
        user.recordFailedLogin(NOW.minusSeconds(30), 5, 15);
        when(repository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));

        service.recordSuccess("alice@example.com", "127.0.0.1");

        assertThat(user.getFailedLogins()).isZero();
        assertThat(user.getLockedUntil()).isNull();
        verify(repository).save(user);
        verify(auditLogger).logSuccess("alice@example.com", "127.0.0.1");
    }

    @Test
    void logsUnknownEmailWithoutSaving() {
        when(repository.findByEmailIgnoreCase("ghost@example.com")).thenReturn(Optional.empty());

        boolean locked = service.recordFailure("ghost@example.com", "127.0.0.1");

        assertThat(locked).isFalse();
        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(auditLogger).logFailure("ghost@example.com", "UNKNOWN_EMAIL", "127.0.0.1");
    }
}
