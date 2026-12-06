package com.smartmess.controller;

import com.smartmess.dto.whatsapp.WhatsappNotificationResponse;
import com.smartmess.service.WhatsappService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/whatsapp")
public class WhatsappController {

    private final WhatsappService whatsappService;

    public WhatsappController(WhatsappService whatsappService) {
        this.whatsappService = whatsappService;
    }

    @GetMapping("/notifications")
    public ResponseEntity<List<WhatsappNotificationResponse>> listNotifications(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        return ResponseEntity.ok(whatsappService.listNotifications(year, month));
    }

    @GetMapping("/preview/{billId}")
    public ResponseEntity<Map<String, String>> previewMessage(@PathVariable Long billId) {
        return ResponseEntity.ok(Map.of("message", whatsappService.previewMessage(billId)));
    }

    @PostMapping("/send/{billId}")
    public ResponseEntity<WhatsappNotificationResponse> sendSingle(@PathVariable Long billId) {
        return ResponseEntity.ok(whatsappService.sendReminderForBill(billId));
    }

    @PostMapping("/send-all")
    public ResponseEntity<List<WhatsappNotificationResponse>> sendAllPending(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        LocalDate now = LocalDate.now();
        int y = year != null ? year : now.getYear();
        int m = month != null ? month : now.getMonthValue();
        return ResponseEntity.ok(whatsappService.sendToAllPending(y, m));
    }

    @PostMapping("/retry/{notificationId}")
    public ResponseEntity<WhatsappNotificationResponse> retry(@PathVariable Long notificationId) {
        return ResponseEntity.ok(whatsappService.retryNotification(notificationId));
    }
}
