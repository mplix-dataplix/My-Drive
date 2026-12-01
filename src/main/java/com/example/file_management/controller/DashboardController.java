package com.example.file_management.controller;
import com.example.file_management.service.FileService;
import com.example.file_management.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final FileService fileService;
    private final UserService userService;

    public DashboardController(FileService fileService, UserService userService) {
        this.fileService=fileService;
        this.userService=userService;
    }

    @GetMapping("/dashboard")
public String showDashboard(HttpSession session, Model model) {

    Long userId=(Long)session.getAttribute("userId");
    if (userId==null) {
        return "redirect:/login";
    }
    model.addAttribute("username", session.getAttribute("username"));
model.addAttribute("items", fileService.getDriveItems(userId));
model.addAttribute("users", userService.listOtherUsers(userId));
return "dashboard";
}
}