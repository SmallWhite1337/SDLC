package by.bsuir.subscope.account;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Репозиторий доступа к таблице {@code app_user} (SDD, 004-information).
 */
public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmailIgnoreCase(String email);
}
