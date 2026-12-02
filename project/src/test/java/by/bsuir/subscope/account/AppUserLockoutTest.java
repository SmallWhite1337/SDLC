package by.bsuir.subscope.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;

class AppUserLockoutTest {

    @Test
    void locksAccountOnFifthFailedAttemptForFifteenMinutes() {
        Instant t0 = Instant.parse("2026-12-02T10:00:00Z");
        AppUser user = new AppUser("user@example.com", "$2a$10$hash", UserRole.USER, t0);

        for (int i = 1; i <= 4; i++) {
            boolean locked = user.recordFailedLogin(t0.plusSeconds(i * 10L), 5, 15);
            assertThat(locked).isFalse();
            assertThat(user.getFailedLogins()).isEqualTo((short) i);
            assertThat(user.isLockedAt(t0.plusSeconds(i * 10L))).isFalse();
        }

        Instant fifthAt = t0.plusSeconds(50);
        boolean lockedOnFifth = user.recordFailedLogin(fifthAt, 5, 15);

        assertThat(lockedOnFifth).isTrue();
        assertThat(user.getFailedLogins()).isEqualTo((short) 5);
        assertThat(user.getLockedUntil()).isEqualTo(fifthAt.plus(15, ChronoUnit.MINUTES));
        assertThat(user.isLockedAt(fifthAt.plus(14, ChronoUnit.MINUTES))).isTrue();
        assertThat(user.isLockedAt(fifthAt.plus(16, ChronoUnit.MINUTES))).isFalse();
    }

    @Test
    void resetsCounterAndLockAfterSuccess() {
        Instant t0 = Instant.parse("2026-12-02T10:00:00Z");
        AppUser user = new AppUser("user@example.com", "$2a$10$hash", UserRole.USER, t0);
        for (int i = 0; i < 5; i++) {
            user.recordFailedLogin(t0, 5, 15);
        }

        user.resetFailedLogins();

        assertThat(user.getFailedLogins()).isZero();
        assertThat(user.getLockedUntil()).isNull();
        assertThat(user.isLockedAt(t0)).isFalse();
    }

    @Test
    void startsFreshCounterAfterPreviousLockExpires() {
        Instant t0 = Instant.parse("2026-12-02T10:00:00Z");
        AppUser user = new AppUser("user@example.com", "$2a$10$hash", UserRole.USER, t0);
        for (int i = 0; i < 5; i++) {
            user.recordFailedLogin(t0, 5, 15);
        }

        Instant afterExpiry = t0.plus(20, ChronoUnit.MINUTES);
        boolean lockedAgain = user.recordFailedLogin(afterExpiry, 5, 15);

        assertThat(lockedAgain).isFalse();
        assertThat(user.getFailedLogins()).isEqualTo((short) 1);
        assertThat(user.getLockedUntil()).isNull();
    }

    @Test
    void detectsAdminBlockedStatus() {
        Instant t0 = Instant.parse("2026-12-02T10:00:00Z");
        AppUser user = new AppUser("blocked@example.com", "$2a$10$hash", UserRole.USER, t0);

        assertThat(user.isBlocked()).isFalse();
        user.setStatus(UserStatus.BLOCKED);
        assertThat(user.isBlocked()).isTrue();
    }
}
