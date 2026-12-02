package by.bsuir.subscope.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

class SubScopeUserDetailsServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-02T12:00:00Z");

    private AppUserRepository repository;
    private SubScopeUserDetailsService userDetailsService;

    @BeforeEach
    void setUp() {
        repository = mock(AppUserRepository.class);
        userDetailsService = new SubScopeUserDetailsService(repository, Clock.fixed(NOW, ZoneId.of("Europe/Minsk")));
    }

    @Test
    void loadsActiveUserWithRole() {
        AppUser user = new AppUser("user@example.com", "$2a$10$hash", UserRole.USER, NOW);
        when(repository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername("user@example.com");

        assertThat(details.getUsername()).isEqualTo("user@example.com");
        assertThat(details.isEnabled()).isTrue();
        assertThat(details.isAccountNonLocked()).isTrue();
        assertThat(details.getAuthorities()).extracting("authority").containsExactly("ROLE_USER");
    }

    @Test
    void marksTemporarilyLockedUserAsAccountLocked() {
        AppUser user = new AppUser("locked@example.com", "$2a$10$hash", UserRole.USER, NOW);
        for (int i = 0; i < 5; i++) {
            user.recordFailedLogin(NOW.minusSeconds(10), 5, 15);
        }
        when(repository.findByEmailIgnoreCase("locked@example.com")).thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername("locked@example.com");

        assertThat(details.isAccountNonLocked()).isFalse();
        assertThat(details.isEnabled()).isTrue();
    }

    @Test
    void marksAdminBlockedUserAsDisabled() {
        AppUser user = new AppUser("blocked@example.com", "$2a$10$hash", UserRole.ADMIN, NOW);
        user.setStatus(UserStatus.BLOCKED);
        when(repository.findByEmailIgnoreCase("blocked@example.com")).thenReturn(Optional.of(user));

        UserDetails details = userDetailsService.loadUserByUsername("blocked@example.com");

        assertThat(details.isEnabled()).isFalse();
        assertThat(details.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
    }

    @Test
    void throwsWhenUserNotFound() {
        when(repository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("missing@example.com"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
