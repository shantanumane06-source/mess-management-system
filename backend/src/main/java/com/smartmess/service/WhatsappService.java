package com.smartmess.service;

import com.smartmess.dto.whatsapp.WhatsappNotificationResponse;
import com.smartmess.entity.MonthlyBill;
import com.smartmess.entity.WhatsappNotification;
import com.smartmess.entity.enums.BillStatus;
import com.smartmess.entity.enums.NotificationStatus;
import com.smartmess.exception.BusinessRuleException;
import com.smartmess.exception.ResourceNotFoundException;
import com.smartmess.repository.MonthlyBillRepository;
import com.smartmess.repository.WhatsappNotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class WhatsappService {

    private static final Logger log = LoggerFactory.getLogger(WhatsappService.class);

    private final WhatsappNotificationRepository notificationRepository;
    private final MonthlyBillRepository billRepository;
    private final SettingService settingService;
    private final AuditLogService auditLogService;
    private final RestTemplate restTemplate;

    public WhatsappService(WhatsappNotificationRepository notificationRepository,
                           MonthlyBillRepository billRepository,
                           SettingService settingService,
                           AuditLogService auditLogService,
                           RestTemplate restTemplate) {
        this.notificationRepository = notificationRepository;
        this.billRepository = billRepository;
        this.settingService = settingService;
        this.auditLogService = auditLogService;
        this.restTemplate = restTemplate;
    }

    public List<WhatsappNotificationResponse> listNotifications(Integer year, Integer month) {
        List<WhatsappNotification> list = (year != null && month != null)
            ? notificationRepository.findByBillPeriod(year, month)
            : notificationRepository.findAllByOrderByCreatedAtDesc();
        return list.stream().map(this::toResponse).toList();
    }

    public String previewMessage(Long billId) {
        MonthlyBill bill = billRepository.findById(billId)
            .orElseThrow(() -> new ResourceNotFoundException("Bill not found with ID: " + billId));
        return buildReminderMessage(bill);
    }

    @Transactional
    public WhatsappNotificationResponse sendReminderForBill(Long billId) {
        MonthlyBill bill = billRepository.findById(billId)
            .orElseThrow(() -> new ResourceNotFoundException("Monthly bill not found with ID: " + billId));

        if (bill.getStatus() == BillStatus.DRAFT) {
            throw new BusinessRuleException(
                "Bill " + bill.getBillNumber() + " must be approved by the owner before sending a WhatsApp reminder.");
        }
        if (bill.getAmountDue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Bill " + bill.getBillNumber() + " has no pending balance.");
        }

        boolean alreadySent = notificationRepository.existsByMonthlyBillIdAndStatusIn(
            billId, List.of(NotificationStatus.SENT, NotificationStatus.DELIVERED));
        if (alreadySent) {
            throw new BusinessRuleException(
                "A WhatsApp reminder has already been sent for bill " + bill.getBillNumber() + ".");
        }

        String templateName = settingService.getValue("whatsapp.template_name", "mess_monthly_bill_reminder");
        WhatsappNotification notification = new WhatsappNotification();
        notification.setCustomer(bill.getCustomer());
        notification.setMonthlyBill(bill);
        notification.setRecipientNumber(bill.getCustomer().getFullMobile());
        notification.setTemplateName(templateName);
        notification.setMessageBody(buildReminderMessage(bill));
        notification.setStatus(NotificationStatus.PENDING);
        notification.setRetryCount(0);
        notification = notificationRepository.save(notification);

        dispatchNotification(notification, bill);
        return toResponse(notificationRepository.save(notification));
    }

    @Transactional
    public List<WhatsappNotificationResponse> sendToAllPending(int year, int month) {
        List<MonthlyBill> bills = billRepository.findDetailedByPeriod(year, month);
        List<WhatsappNotificationResponse> results = new ArrayList<>();

        for (MonthlyBill bill : bills) {
            if (bill.getStatus() == BillStatus.DRAFT) {
                continue; // Only approved bills with pending balance
            }
            if (bill.getAmountDue().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            boolean alreadySent = notificationRepository.existsByMonthlyBillIdAndStatusIn(
                bill.getId(), List.of(NotificationStatus.SENT, NotificationStatus.DELIVERED));
            if (alreadySent) {
                continue;
            }
            results.add(sendReminderForBill(bill.getId()));
        }
        return results;
    }

    @Transactional
    public WhatsappNotificationResponse retryNotification(Long notificationId) {
        WhatsappNotification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> new ResourceNotFoundException("Notification not found with ID: " + notificationId));

        if (notification.getStatus() == NotificationStatus.SENT || notification.getStatus() == NotificationStatus.DELIVERED) {
            throw new BusinessRuleException("This notification was already sent successfully.");
        }

        notification.setRetryCount(notification.getRetryCount() + 1);
        notification.setErrorMessage(null);
        dispatchNotification(notification, notification.getMonthlyBill());
        return toResponse(notificationRepository.save(notification));
    }

    private void dispatchNotification(WhatsappNotification notification, MonthlyBill bill) {
        String mode = settingService.getValue("whatsapp.mode", "SIMULATION");
        String phoneNumberId = settingService.getValue("whatsapp.phone_number_id", "");
        String accessToken = settingService.getValue("whatsapp.access_token", "");

        if (!"LIVE".equalsIgnoreCase(mode)) {
            notification.setStatus(NotificationStatus.DELIVERED);
            notification.setProviderMessageId("wamid.sim." + UUID.randomUUID().toString().substring(0, 12));
            notification.setSentAt(LocalDateTime.now());
            notification.setErrorMessage(null);
            log.info("[SIMULATION] WhatsApp reminder sent to {} for bill {}",
                notification.getRecipientNumber(), bill.getBillNumber());
            auditLogService.log("WHATSAPP", notification.getId(), "SIMULATED_SEND", null,
                notification.getRecipientNumber(), "Simulated WhatsApp bill reminder for " + bill.getBillNumber());
            return;
        }

        if (phoneNumberId.isBlank() || accessToken.isBlank()) {
            notification.setStatus(NotificationStatus.FAILED);
            notification.setErrorMessage("WhatsApp Cloud API Phone Number ID or Access Token is missing in Settings.");
            return;
        }

        try {
            String apiUrl = settingService.getValue("whatsapp.api_url", "https://graph.facebook.com/v19.0");
            String endpoint = apiUrl.replaceAll("/$", "") + "/" + phoneNumberId + "/messages";
            boolean useTemplate = Boolean.parseBoolean(settingService.getValue("whatsapp.use_template", "false"));

            String recipientDigits = notification.getRecipientNumber().replaceAll("[^0-9]", "");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("messaging_product", "whatsapp");
            payload.put("to", recipientDigits);

            if (useTemplate) {
                payload.put("type", "template");
                Map<String, Object> template = new LinkedHashMap<>();
                template.put("name", notification.getTemplateName());
                template.put("language", Map.of("code", "en"));

                String period = Month.of(bill.getBillingMonth()).getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                    + " " + bill.getBillingYear();
                BigDecimal applied = bill.getAdvanceApplied().add(bill.getOtherPayments());

                List<Map<String, Object>> params = List.of(
                    Map.of("type", "text", "text", bill.getCustomer().getFullName()),
                    Map.of("type", "text", "text", period),
                    Map.of("type", "text", "text", String.valueOf(bill.getTotalTiffins())),
                    Map.of("type", "text", "text", bill.getPricePerTiffinSnapshot().toPlainString()),
                    Map.of("type", "text", "text", bill.getGrossAmount().toPlainString()),
                    Map.of("type", "text", "text", applied.toPlainString()),
                    Map.of("type", "text", "text", bill.getAmountDue().toPlainString())
                );
                template.put("components", List.of(Map.of("type", "body", "parameters", params)));
                payload.put("template", template);
            } else {
                payload.put("type", "text");
                payload.put("text", Map.of("preview_url", false, "body", notification.getMessageBody()));
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(accessToken);

            ResponseEntity<Map> response = restTemplate.exchange(
                endpoint, HttpMethod.POST, new HttpEntity<>(payload, headers), Map.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                notification.setStatus(NotificationStatus.SENT);
                notification.setSentAt(LocalDateTime.now());
                notification.setErrorMessage(null);
                Object messagesObj = response.getBody().get("messages");
                if (messagesObj instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof Map<?, ?> m) {
                    Object id = m.get("id");
                    if (id != null) {
                        notification.setProviderMessageId(String.valueOf(id));
                    }
                }
                auditLogService.log("WHATSAPP", notification.getId(), "LIVE_SEND", null,
                    notification.getRecipientNumber(), "Sent WhatsApp reminder for " + bill.getBillNumber());
            } else {
                notification.setStatus(NotificationStatus.FAILED);
                notification.setErrorMessage("Unexpected HTTP status: " + response.getStatusCode());
            }
        } catch (Exception ex) {
            notification.setStatus(NotificationStatus.FAILED);
            String msg = ex.getMessage() != null ? ex.getMessage() : "Unknown WhatsApp API error";
            notification.setErrorMessage(msg.length() > 480 ? msg.substring(0, 480) : msg);
            log.error("Failed to send WhatsApp reminder for bill {}: {}", bill.getBillNumber(), msg);
        }
    }

    public String buildReminderMessage(MonthlyBill bill) {
        String monthName = Month.of(bill.getBillingMonth()).getDisplayName(TextStyle.FULL, Locale.ENGLISH)
            + " " + bill.getBillingYear();
        BigDecimal totalPaymentsApplied = bill.getAdvanceApplied().add(bill.getOtherPayments());

        return String.format(
            "Hello %s,%n%n" +
            "Your mess bill for %s is ready.%n%n" +
            "Total Tiffins: %d%n" +
            "Price Per Tiffin: ₹%s%n" +
            "Total Monthly Charges: ₹%s%n" +
            "Advance/Payments Applied: ₹%s%n" +
            "Remaining Amount: ₹%s%n%n" +
            "Please complete your pending payment.%n%n" +
            "Thank you for choosing our mess service!",
            bill.getCustomer().getFullName(),
            monthName,
            bill.getTotalTiffins(),
            bill.getPricePerTiffinSnapshot().toPlainString(),
            bill.getGrossAmount().toPlainString(),
            totalPaymentsApplied.toPlainString(),
            bill.getAmountDue().toPlainString()
        );
    }

    private WhatsappNotificationResponse toResponse(WhatsappNotification w) {
        WhatsappNotificationResponse dto = new WhatsappNotificationResponse();
        dto.setId(w.getId());
        dto.setCustomerId(w.getCustomer().getId());
        dto.setCustomerCode(w.getCustomer().getCustomerCode());
        dto.setCustomerName(w.getCustomer().getFullName());
        dto.setMonthlyBillId(w.getMonthlyBill().getId());
        dto.setBillNumber(w.getMonthlyBill().getBillNumber());
        String period = Month.of(w.getMonthlyBill().getBillingMonth()).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
            + " " + w.getMonthlyBill().getBillingYear();
        dto.setBillingPeriod(period);
        dto.setAmountDue(w.getMonthlyBill().getAmountDue());
        dto.setRecipientNumber(w.getRecipientNumber());
        dto.setTemplateName(w.getTemplateName());
        dto.setMessageBody(w.getMessageBody());
        dto.setStatus(w.getStatus());
        dto.setProviderMessageId(w.getProviderMessageId());
        dto.setErrorMessage(w.getErrorMessage());
        dto.setRetryCount(w.getRetryCount());
        dto.setSentAt(w.getSentAt());
        dto.setCreatedAt(w.getCreatedAt());
        return dto;
    }
}
