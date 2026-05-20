package com.internship.management.internshipmanagementbackend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.internship.management.internshipmanagementbackend.model.User;
import com.internship.management.internshipmanagementbackend.repository.UserRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/users")
@CrossOrigin(origins = "http://localhost:4200") // Angular'dan gelen isteklere izin veriyoruz
public class AdminUserController {

    private final UserRepository userRepository;

    public AdminUserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // 1. Angular'daki loadRealUsers() fonksiyonunun attığı GET isteğini karşılar
    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {
        List<User> users = userRepository.findAll();
        return ResponseEntity.ok(users);
    }

    // 2. Angular'daki toggleUserStatus() fonksiyonunun attığı PUT isteğini karşılar
    @PutMapping("/{userId}/status")
    public ResponseEntity<?> updateUserStatus(@PathVariable Long userId, @RequestBody Map<String, Boolean> payload) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı"));
        
        // MySQL'deki 'active' (tinyint) kolonunu günceller
        user.setActive(payload.get("active")); 
        userRepository.save(user);
        
        return ResponseEntity.ok().build();
    }

    // 3. Angular'daki deleteUser() fonksiyonunun attığı DELETE isteğini karşılar
    @DeleteMapping("/{userId}")
    public ResponseEntity<?> deleteUser(@PathVariable Long userId) {
        userRepository.deleteById(userId);
        return ResponseEntity.ok().build();
    }
}