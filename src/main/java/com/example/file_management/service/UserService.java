package com.example.file_management.service;
import com.example.file_management.dao.UserDAO;
import com.example.file_management.model.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class UserService {

    private static final int MAX_USERNAME_LENGTH=50;   
    private static final int MAX_PASSWORD_BYTES=72;  

    private final UserDAO userDAO;
    private final BCryptPasswordEncoder passwordEncoder;

    public UserService(UserDAO userDAO,BCryptPasswordEncoder passwordEncoder) {
        this.userDAO=userDAO;
        this.passwordEncoder=passwordEncoder;
    }

    public String registerUser(User user) {
        if(user.getUsername()==null||user.getUsername().trim().isEmpty()) 
            {
            return "Username cannot be empty";
        }


        if(user.getEmail()==null||user.getEmail().trim().isEmpty()) 
            {
            return "Email cannot be empty";
        }
        if(user.getPassword()==null||user.getPassword().length()<8)
             {
            return "Password must contain at least 8 characters";
        }
        if(userDAO.existsByEmail(user.getEmail().trim())) {
            return "Email already registered";
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return userDAO.save(user)>0 ? "Registration successful":"Registration failed";
    }

    public User loginUser(String email,String password) {
        User user=userDAO.findByEmail(email);
        if(user==null) 
            {
            return null;
        }
        return passwordEncoder.matches(password,user.getPassword()) ? user:null;
    }

   
    public List<User> listOtherUsers(Long userId) {
        List<User> users=userDAO.findAllExcept(userId);
        users.forEach(u -> u.setPassword(null));
        return users;
    }

    public User getUser(Long userId) {
        return userDAO.findById(userId);
    }

    public String updateUsername(Long userId,String username) 
    {
        String trimmed=username==null? "" :username.trim();
        if(trimmed.isEmpty()) 
        {
            return "Username cannot be empty";
        }
        if(trimmed.length()>MAX_USERNAME_LENGTH)
             {
            return "Username must be at most "+MAX_USERNAME_LENGTH+" characters";
        }
        return userDAO.updateUsername(userId,trimmed)==1 ? null : "Could not update username";
    }

    public String changePassword(Long userId,String currentPassword,String newPassword,String confirmPassword) {
        User user=userDAO.findById(userId);
   if (user==null) {
            return "Account not found";
        }
        if(currentPassword==null||!passwordEncoder.matches(currentPassword,user.getPassword())) 
            {
            return "Current password is incorrect";
        }
        if(newPassword==null||newPassword.length()<8) 
        {
            return "New password must contain at least 8 characters";
        }



        if(newPassword.getBytes(StandardCharsets.UTF_8).length>MAX_PASSWORD_BYTES)
             {
            return "New password is too long";
        }
        if(!newPassword.equals(confirmPassword))
            
        {
            return "New passwords do not match";

        }
        if(passwordEncoder.matches(newPassword,user.getPassword())) 
            
            {
            return "New password must be different from the current one";
        }
        return userDAO.updatePassword(userId,passwordEncoder.encode(newPassword)) == 1 ? null : "Could not update password";
    }
}