# Ход реализации SubScope 1.0 по согласованному плану v3

Документ фиксирует фактическое выполнение задач согласованного плана [plan.md](plan.md) (версия v3) в учебном репозитории `SmallWhite1337/SDLC` (каталог `project/`).

## Итерация 1 (23.11.2026 – 27.11.2026): каркас проекта, миграции, API НБ РБ и расчётное ядро

Выполнена в ветке `lab5` (PR #6): создан каркас Spring Boot 3.5.16 (Java 17), миграции Flyway (`V1__init.sql`, `V2__categories.sql`), конвейер CI в GitHub Actions (`mvn -B verify`), проверка интеграции (POC) и HTTP-клиент API НБ РБ с тайм-аутом 5 с, а также досрочно реализовано расчётное ядро `Money`, `MoneyConverter`, `BillingPeriod`, `CostCalculator` (30 модульных тестов JUnit 5).

## Итерация 2 (30.11.2026 – 04.12.2026): F-01 «Учётные записи» — аутентификация, защита от перебора и журналирование

Цель этапа по плану v3: реализация подсистемы входа в систему SubScope (`UC-02`, `UC-13`, `UC-14`, `UC-15`) на базе Spring Security с сеансовой аутентификацией, хешированием паролей BCrypt (cost 10), CSRF-защитой форм, временной блокировкой после 5 неудачных попыток на 15 минут, разграничением ролей `USER` / `ADMIN` и журналированием событий входа без утечки паролей.

Требования: `REQ-FUNC-002`, `REQ-FUNC-018-2`, `REQ-FUNC-021`, `REQ-SEC-001`, `REQ-SEC-003`, `REQ-OBS-001`.

| № | Задача плана | Требование | Где в проекте | Проверка | Статус |
|---|---|---|---|---|---|
| 1 | T-01.1: Сущность `AppUser`, роли `UserRole`, статусы `UserStatus`, репозиторий `AppUserRepository` | REQ-FUNC-002, REQ-SEC-001 | `project/src/main/java/by/bsuir/subscope/account/` | `AppUserLockoutTest` (4 теста) | выполнено |
| 2 | T-01.1: Адаптер `SubScopeUserDetailsService` и конфигурация `SecurityConfig` (BCrypt cost 10, CSRF, `SessionRegistry`, `/admin/**`) | REQ-FUNC-002, REQ-FUNC-021, REQ-SEC-001, REQ-SEC-003 | `account/SubScopeUserDetailsService.java`, `web/SecurityConfig.java` | `SubScopeUserDetailsServiceTest` (4 теста), `LoginSecurityWebTest` (7 тестов) | выполнено |
| 3 | T-01.1: Контроллер `LoginController` и шаблон Thymeleaf `login.html` | REQ-FUNC-002, REQ-INT-001, ADR-0002 | `web/LoginController.java`, `resources/templates/login.html` | `LoginSecurityWebTest` (проверка 200 OK, CSRF 403, редиректы) | выполнено |
| 4 | T-01.2: Временная блокировка после 5 неудачных попыток на 15 минут (`LoginAttemptService`, `LoginFailureHandler`, `LoginSuccessHandler`) | REQ-SEC-001, UC-14 | `account/LoginAttemptService.java`, `web/LoginFailureHandler.java`, `web/LoginSuccessHandler.java` | `LoginAttemptServiceTest` (3 теста), `LoginSecurityWebTest` | выполнено |
| 5 | T-11.1: Журналирование событий входа и блокировок (`AuthAuditLogger` / SLF4J Logback) | REQ-OBS-001, SYS-NF-05, UC-15 | `account/AuthAuditLogger.java` | проверка вызовов `logSuccess`, `logFailure`, `logLockout` в `LoginAttemptServiceTest` | выполнено |

Итоговый результат сборки `mvn verify` в ветке `lab6`: **48 из 48 тестов пройдены** (10 тестовых классов: 30 тестов итерации 1 + 18 новых тестов аутентификации, блокировки и веб-безопасности), собран исполняемый архив `project/target/subscope.jar`.
