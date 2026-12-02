package by.bsuir.subscope.account;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Сущность учётной записи пользователя ({@code app_user}, SDD 004-information, V1__init.sql).
 *
 * <p>Хранит хеш пароля BCrypt, роль доступа, статус блокировки администратором,
 * счётчик неудачных попыток входа и время окончания временной блокировки (REQ-SEC-001, ADR-0006).
 */
@Entity
@Table(name = "app_user")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 60)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private UserRole role = UserRole.USER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private UserStatus status = UserStatus.ACTIVE;

    @Column(name = "base_currency", nullable = false, length = 3)
    private String baseCurrency = "BYN";

    @Column(name = "unused_threshold", nullable = false)
    private short unusedThreshold = 2;

    @Column(name = "reminder_days", nullable = false)
    private short reminderDays = 3;

    @Column(name = "remind_charges", nullable = false)
    private boolean remindCharges = true;

    @Column(name = "remind_trials", nullable = false)
    private boolean remindTrials = true;

    @Column(nullable = false, length = 10)
    private String channel = "EMAIL";

    @Column(name = "telegram_chat_id", unique = true)
    private Long telegramChatId;

    @Column(name = "monthly_limit", precision = 12, scale = 2)
    private BigDecimal monthlyLimit;

    @Column(name = "failed_logins", nullable = false)
    private short failedLogins = 0;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "consent_at", nullable = false)
    private Instant consentAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AppUser() {
    }

    public AppUser(String email, String passwordHash, UserRole role, Instant now) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.status = UserStatus.ACTIVE;
        this.consentAt = now;
        this.createdAt = now;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public UserRole getRole() {
        return role;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }

    public short getFailedLogins() {
        return failedLogins;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public boolean isBlocked() {
        return status == UserStatus.BLOCKED;
    }

    public boolean isLockedAt(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    /**
     * Фиксирует неудачную попытку входа; при достижении порога {@code maxAttempts}
     * устанавливает временную блокировку на {@code lockMinutes} минут (UC-14, REQ-SEC-001).
     *
     * @return {@code true}, если в результате этой попытки активирована временная блокировка
     */
    public boolean recordFailedLogin(Instant now, int maxAttempts, int lockMinutes) {
        if (lockedUntil != null && !lockedUntil.isAfter(now)) {
            this.failedLogins = 0;
            this.lockedUntil = null;
        }
        this.failedLogins++;
        if (this.failedLogins >= maxAttempts) {
            this.lockedUntil = now.plus(lockMinutes, ChronoUnit.MINUTES);
            return true;
        }
        return false;
    }

    /** Сбрасывает счётчик неудачных попыток и снимает временную блокировку после успешного входа. */
    public void resetFailedLogins() {
        this.failedLogins = 0;
        this.lockedUntil = null;
    }
}
