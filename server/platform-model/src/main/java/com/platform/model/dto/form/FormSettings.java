package com.platform.model.dto.form;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FormSettings {
    private String themeColor;
    private Boolean showProgressBar;
    private Boolean requireLogin;
    private String confirmationMessage;
    private String redirectUrl;
    private String notifyEmail;
    private String closedMessage;
}
