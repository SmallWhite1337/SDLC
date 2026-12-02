package by.bsuir.subscope.account;

import java.time.Clock;
import java.time.Instant;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Адаптер загрузки учётных записей для Spring Security (UC-13, ADR-0006).
 *
 * <p>Преобразует сущность {@link AppUser} в {@link UserDetails}, передавая признаки
 * блокировки администратором ({@code disabled}) и временной блокировки ({@code accountLocked}).
 */
@Service
public class SubScopeUserDetailsService implements UserDetailsService {

    private final AppUserRepository userRepository;
    private final Clock clock;

    public SubScopeUserDetailsService(AppUserRepository userRepository, Clock clock) {
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String normalized = email == null ? "" : email.trim();
        AppUser appUser = userRepository.findByEmailIgnoreCase(normalized)
                .orElseThrow(() -> new UsernameNotFoundException("Учётная запись не найдена"));

        Instant now = clock.instant();
        return User.withUsername(appUser.getEmail())
                .password(appUser.getPasswordHash())
                .roles(appUser.getRole().name())
                .disabled(appUser.isBlocked())
                .accountLocked(appUser.isLockedAt(now))
                .build();
    }
}
