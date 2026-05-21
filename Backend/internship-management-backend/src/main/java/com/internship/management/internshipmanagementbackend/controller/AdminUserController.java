package com.internship.management.internshipmanagementbackend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.internship.management.internshipmanagementbackend.model.User;
import com.internship.management.internshipmanagementbackend.repository.UserRepository;

import jakarta.persistence.EntityManager;

@RestController
@RequestMapping("/api/admin/users")
@CrossOrigin(origins = "http://localhost:4200") 
public class AdminUserController {

    private final UserRepository userRepository;
    private final EntityManager entityManager; // Veritabanına doğrudan (native) müdahale etmek için eklendi

    public AdminUserController(UserRepository userRepository, EntityManager entityManager) {
        this.userRepository = userRepository;
        this.entityManager = entityManager;
    }

    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {
        List<User> users = userRepository.findAll();
        return ResponseEntity.ok(users);
    }

    @PutMapping("/{userId}/status")
    public ResponseEntity<?> updateUserStatus(@PathVariable Long userId, @RequestBody Map<String, Boolean> payload) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı"));
        
        user.setActive(payload.get("active")); 
        userRepository.save(user);
        
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{userId}")
    @Transactional 
    public ResponseEntity<?> deleteUser(@PathVariable Long userId) {
        try {
            // ADIM 1: Yabancı anahtar (Foreign Key) hatası yememek için önce alt tablolardaki izleri siliyoruz.
            entityManager.createNativeQuery("DELETE FROM refresh_tokens WHERE user_id = :id").setParameter("id", userId).executeUpdate();
            
            entityManager.createNativeQuery("DELETE FROM notifications WHERE user_id = :id").setParameter("id", userId).executeUpdate();
            
            // Kullanıcının rolüne göre detay tablolarını siliyoruz
            entityManager.createNativeQuery("DELETE FROM students WHERE user_id = :id").setParameter("id", userId).executeUpdate();
            entityManager.createNativeQuery("DELETE FROM coordinators WHERE user_id = :id").setParameter("id", userId).executeUpdate();
            entityManager.createNativeQuery("DELETE FROM admins WHERE user_id = :id").setParameter("id", userId).executeUpdate();

            // ADIM 2: Alt tablolar temizlendiğine göre, ana kullanıcıyı güvenle silebiliriz.
            userRepository.deleteById(userId);
            
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("message", "User could not be deleted due to existing records."));
        }
    }
}