package com.athletiq.controller;

import com.athletiq.dto.AuthDtos.ProfileUpdateRequest;
import com.athletiq.entity.Notification;
import com.athletiq.security.AccessGuard;
import com.athletiq.service.NotificationService;
import com.athletiq.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class UserController {

    private final UserService userService;
    private final NotificationService notificationService;
    private final AccessGuard accessGuard;

    public UserController(UserService userService, NotificationService notificationService, AccessGuard accessGuard) {
        this.userService = userService;
        this.notificationService = notificationService;
        this.accessGuard = accessGuard;
    }

    @GetMapping("/users/profile")
    public ResponseEntity<Map<String, Object>> getProfile() {
        return ResponseEntity.ok(userService.getProfile());
    }

    @PutMapping("/users/profile")
    public ResponseEntity<Map<String, Object>> updateProfile(@RequestBody ProfileUpdateRequest req) {
        return ResponseEntity.ok(userService.updateProfile(req));
    }

    @DeleteMapping("/users/me/data")
    public ResponseEntity<Map<String, Object>> deleteMyData() {
        return ResponseEntity.ok(userService.deleteMyVideoAndAnalysisData());
    }

    @GetMapping("/notifications")
    public ResponseEntity<List<Notification>> getNotifications() {
        return ResponseEntity.ok(notificationService.getForUser(accessGuard.currentUser().getUserId()));
    }

    @PostMapping("/notifications/{id}/read")
    public ResponseEntity<Map<String, String>> markNotificationRead(@PathVariable Long id) {
        notificationService.markRead(id, accessGuard.currentUser().getUserId());
        return ResponseEntity.ok(Map.of("status", "READ"));
    }
}
