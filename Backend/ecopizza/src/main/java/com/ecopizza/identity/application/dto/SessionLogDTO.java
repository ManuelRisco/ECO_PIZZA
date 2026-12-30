package com.ecopizza.identity.application.dto;

import com.ecopizza.identity.domain.model.SessionLog;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class SessionLogDTO {

    private Long id;
    private Integer userId;
    private String userName;
    private String sessionToken;
    private LocalDateTime loginTime;
    private LocalDateTime lastActivityTime;
    private LocalDateTime logoutTime;
    private String ipAddress;
    private String userAgent;
    private String deviceType;
    private String browser;
    private String location;
    private Boolean isActive;
    private String logoutReason;
    private LocalDateTime createdAt;
    private Long sessionDuration;

    public SessionLogDTO(SessionLog sessionLog) {
        this.id = sessionLog.getId();
        this.userId = sessionLog.getUserId();
        this.sessionToken = sessionLog.getSessionToken();
        this.loginTime = sessionLog.getLoginTime();
        this.lastActivityTime = sessionLog.getLoginTime();
        this.logoutTime = sessionLog.getLogoutTime();
        this.ipAddress = sessionLog.getIpAddress();
        this.userAgent = sessionLog.getUserAgent();
        this.deviceType = sessionLog.getDeviceType();
        this.browser = sessionLog.getBrowser();
        this.location = sessionLog.getLocation();
        this.isActive = sessionLog.getIsActive();
        this.logoutReason = sessionLog.getLogoutReason() != null ? sessionLog.getLogoutReason().name() : null;
        this.createdAt = sessionLog.getCreatedAt();
        this.sessionDuration = sessionLog.getSessionDuration();
    }
}
