package com.ovchiyan.cryptoalert.notification;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /** Newest first. The live page at / calls this every 3 seconds. */
    @GetMapping("/notifications")
    public List<NotificationResponse> recent(@RequestParam(defaultValue = "50") int limit) {
        return notificationService.recent(limit);
    }
}
