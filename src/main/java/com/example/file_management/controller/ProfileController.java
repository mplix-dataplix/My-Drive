package com.example.file_management.controller;
import com.example.file_management.model.User;
import com.example.file_management.service.FileService;
import com.example.file_management.service.UserService;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ProfileController {

    private final UserService userService;
    private final FileService fileService;

    public ProfileController(UserService userService,FileService fileService) {
        this.userService=userService;
        this.fileService=fileService;
    }

    @GetMapping("/profile")
    public String showProfile(HttpSession session, Model model) {
        Long userId=(Long) session.getAttribute("userId");
        if (userId==null) 
            return "redirect:/login";

        User user=userService.getUser(userId);
        if(user==null) 
        {     
            
            
            session.invalidate();
            return "redirect:/login";
        }

        long[] usage=fileService.getUsage(userId);
        model.addAttribute("user",user);
        model.addAttribute("fileCount",usage[0]);
        model.addAttribute("storageUsed",usage[1]);
        return "profile";
    }

    @PostMapping("/profile/username")
    public String updateUsername(@RequestParam String username,HttpSession session, RedirectAttributes redirectAttributes) 
    {


        Long userId=(Long) session.getAttribute("userId");
        if (userId==null) 
            return "redirect:/login";

        String error=userService.updateUsername(userId, username);
        if(error==null) 
            
            {
            session.setAttribute("username", username.trim());  
            redirectAttributes.addFlashAttribute("success","Username updated");
        } 
        
        else {
            redirectAttributes.addFlashAttribute("error",error);
        }
        return "redirect:/profile";
    }

    @PostMapping("/profile/password")
public String changePassword(@RequestParam String currentPassword,@RequestParam String newPassword,@RequestParam String confirmPassword,HttpSession session, RedirectAttributes redirectAttributes) 
    
    {
        Long userId=(Long) session.getAttribute("userId");
        if(userId==null) 
            return "redirect:/login";

        String error= userService.changePassword(userId,currentPassword,newPassword,confirmPassword);
        if(error==null) 
            {
            redirectAttributes.addFlashAttribute("success","Password updated successfully");
        } 
        
        else 
            
            {
            redirectAttributes.addFlashAttribute("error",error);
        }
        return "redirect:/profile";
    }
 
    
}
