package com.ecopizza.identity.domain.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;

public class SessionLog {

    private Long id;
    private Integer userId;
    private String sessionToken;
    private LocalDateTime loginTime;
    private LocalDateTime logoutTime;
    private String ipAddress;
    private String userAgent;
    private String deviceType;
    private String browser;
    private String location;
    private Boolean isActive = true;
    private LogoutReason logoutReason;
    private LocalDateTime createdAt;

    public enum LogoutReason {
        MANUAL,
        TIMEOUT,
        TOKEN_EXPIRED,
        FORCED,
        SECURITY
    }

    public SessionLog() {
    }

    public SessionLog(Integer userId, String sessionToken, String ipAddress, String userAgent) {
        this.userId = userId;
        this.sessionToken = sessionToken;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.loginTime = LocalDateTime.now();
        this.createdAt = LocalDateTime.now();
        this.isActive = true;
    }

    public SessionLog(Long id, Integer userId, String sessionToken, LocalDateTime loginTime,
                      LocalDateTime logoutTime, String ipAddress, String userAgent, String deviceType,
                      String browser, String location, Boolean isActive, LogoutReason logoutReason,
                      LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.sessionToken = sessionToken;
        this.loginTime = loginTime;
        this.logoutTime = logoutTime;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.deviceType = deviceType;
        this.browser = browser;
        this.location = location;
        this.isActive = isActive != null ? isActive : true;
        this.logoutReason = logoutReason;
        this.createdAt = createdAt;
    }

    public static SessionLog start(Integer userId, String sessionToken, String ipAddress, String userAgent) {
        if (sessionToken == null || sessionToken.trim().isEmpty()) {
            throw new IllegalArgumentException("El token de sesi\u00f3n no puede estar vac\u00edo");
        }
        String cleanIp = AuditLog.normalizeIp(ipAddress);
        SessionLog sessionLog = new SessionLog(userId, sessionToken, cleanIp, userAgent);
        sessionLog.setDeviceType(detectDeviceType(userAgent));
        sessionLog.setBrowser(detectBrowser(userAgent));
        return sessionLog;
    }

    public void endSession(LogoutReason reason) {
        this.isActive = false;
        this.logoutTime = LocalDateTime.now();
        this.logoutReason = reason;
    }

    public Long getSessionDuration() {
        if (loginTime == null) {
            return 0L;
        }
        if (logoutTime == null) {
            return Duration.between(loginTime, LocalDateTime.now()).toMinutes();
        }
        return Duration.between(loginTime, logoutTime).toMinutes();
    }

    public boolean isCurrentlyActive() {
        return Boolean.TRUE.equals(isActive) && logoutTime == null;
    }

    private static String detectDeviceType(String userAgent) {
        if (userAgent == null) return "Unknown";
        String lower = userAgent.toLowerCase(Locale.ROOT);
        if (lower.contains("mobile") || lower.contains("android") || lower.contains("iphone")) {
            return "Mobile";
        } else if (lower.contains("tablet") || lower.contains("ipad")) {
            return "Tablet";
        }
        return "Desktop";
    }

    private static String detectBrowser(String userAgent) {
        if (userAgent == null) return "Unknown";
        String lower = userAgent.toLowerCase(Locale.ROOT);
        if (lower.contains("edg")) return "Edge";
        if (lower.contains("chrome")) return "Chrome";
        if (lower.contains("firefox")) return "Firefox";
        if (lower.contains("safari")) return "Safari";
        if (lower.contains("opera") || lower.contains("opr")) return "Opera";
        return "Other";
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public String getSessionToken() { return sessionToken; }
    public void setSessionToken(String sessionToken) { this.sessionToken = sessionToken; }
    public LocalDateTime getLoginTime() { return loginTime; }
    public void setLoginTime(LocalDateTime loginTime) { this.loginTime = loginTime; }
    public LocalDateTime getLogoutTime() { return logoutTime; }
    public void setLogoutTime(LocalDateTime logoutTime) { this.logoutTime = logoutTime; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
    public String getDeviceType() { return deviceType; }
    public void setDeviceType(String deviceType) { this.deviceType = deviceType; }
    public String getBrowser() { return browser; }
    public void setBrowser(String browser) { this.browser = browser; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }
    public LogoutReason getLogoutReason() { return logoutReason; }
    public void setLogoutReason(LogoutReason logoutReason) { this.logoutReason = logoutReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
