package com.example.file_management.controller;
import com.example.file_management.model.User;
import com.example.file_management.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.stereotype.Controller;
//import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/register")
    public String showRegisterPage() {
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(@ModelAttribute User user,RedirectAttributes redirectAttributes) {
        String result=userService.registerUser(user);
        if (result.equals("Registration successful")) {
            redirectAttributes.addFlashAttribute("success",result);
            return "redirect:/login";
        }

        redirectAttributes.addFlashAttribute("error",result);
        return "redirect:/register";
    }

    @GetMapping("/login")
    public String showLoginPage() {
        return "login";
    }

@PostMapping("/login")
public String loginUser(@RequestParam String email,@RequestParam String password,HttpSession session,RedirectAttributes redirectAttributes) {
    User user=userService.loginUser(email, password);
    if(user!=null) {
        session.setAttribute("userId",user.getUserId());
        session.setAttribute("username",user.getUsername());
        return "redirect:/dashboard";
    }

    redirectAttributes.addFlashAttribute("error","Invalid email or password");
    return "redirect:/login";
}

@PostMapping("/logout")
public String logoutUser(HttpSession session) {
    session.invalidate();
    return "redirect:/login";
}

}
//java method for session
//merging
//breadcrumb
