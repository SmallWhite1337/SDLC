package by.bsuir.subscope.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Веб-контроллер страницы входа в систему SubScope (UC-02, ADR-0002, SDD 005-interface).
 */
@Controller
public class LoginController {

    @GetMapping("/login")
    public String loginPage(
            @RequestParam(name = "error", required = false) String error,
            @RequestParam(name = "locked", required = false) String locked,
            @RequestParam(name = "blocked", required = false) String blocked,
            @RequestParam(name = "logout", required = false) String logout,
            Model model
    ) {
        if (error != null) {
            model.addAttribute("errorMessage", "Неверный адрес электронной почты или пароль.");
        } else if (locked != null) {
            model.addAttribute("errorMessage", "Превышено число попыток входа. Повторите через 15 минут.");
        } else if (blocked != null) {
            model.addAttribute("errorMessage", "Учётная запись заблокирована администратором.");
        }
        if (logout != null) {
            model.addAttribute("infoMessage", "Вы вышли из системы.");
        }
        return "login";
    }
}
