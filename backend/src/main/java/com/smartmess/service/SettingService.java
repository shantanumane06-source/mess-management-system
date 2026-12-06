package com.smartmess.service;

import com.smartmess.entity.AppSetting;
import com.smartmess.repository.AppSettingRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class SettingService {

    private final AppSettingRepository settingRepository;

    private static final Map<String, String[]> DEFAULTS = new LinkedHashMap<>();

    static {
        DEFAULTS.put("mess.name", new String[]{"Annapurna Smart Mess", "Mess display name on bills and receipts"});
        DEFAULTS.put("mess.address", new String[]{"12, MG Road, Near University Gate, Pune - 411004", "Mess address printed on PDF bills"});
        DEFAULTS.put("mess.phone", new String[]{"+91 9876543210", "Owner contact number"});
        DEFAULTS.put("mess.default_tiffin_price", new String[]{"70.00", "Default price per tiffin for new customers"});
        DEFAULTS.put("whatsapp.mode", new String[]{"SIMULATION", "LIVE or SIMULATION"});
        DEFAULTS.put("whatsapp.api_url", new String[]{"https://graph.facebook.com/v19.0", "Meta WhatsApp Cloud API base URL"});
        DEFAULTS.put("whatsapp.phone_number_id", new String[]{"", "WhatsApp Business Phone Number ID"});
        DEFAULTS.put("whatsapp.access_token", new String[]{"", "WhatsApp Cloud API Bearer Token"});
        DEFAULTS.put("whatsapp.template_name", new String[]{"mess_monthly_bill_reminder", "Approved WhatsApp template name"});
        DEFAULTS.put("whatsapp.use_template", new String[]{"false", "Use structured template payload in LIVE mode"});
    }

    public SettingService(AppSettingRepository settingRepository) {
        this.settingRepository = settingRepository;
    }

    @PostConstruct
    @Transactional
    public void ensureDefaults() {
        for (Map.Entry<String, String[]> entry : DEFAULTS.entrySet()) {
            if (!settingRepository.existsById(entry.getKey())) {
                settingRepository.save(new AppSetting(entry.getKey(), entry.getValue()[0], entry.getValue()[1]));
            }
        }
    }

    public Map<String, String> getAllSettings() {
        ensureDefaults();
        Map<String, String> map = new LinkedHashMap<>();
        for (AppSetting s : settingRepository.findAll()) {
            map.put(s.getSettingKey(), s.getSettingValue());
        }
        return map;
    }

    public String getValue(String key, String fallback) {
        return settingRepository.findById(key)
            .map(AppSetting::getSettingValue)
            .orElse(fallback);
    }

    @Transactional
    public Map<String, String> updateSettings(Map<String, String> updates) {
        for (Map.Entry<String, String> entry : updates.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue() != null ? entry.getValue().trim() : "";
            AppSetting setting = settingRepository.findById(key)
                .orElse(new AppSetting(key, value, DEFAULTS.containsKey(key) ? DEFAULTS.get(key)[1] : "Custom setting"));
            setting.setSettingValue(value);
            settingRepository.save(setting);
        }
        return getAllSettings();
    }
}
