package com.booknest.notification.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailAlertRequest {
    @NotBlank private String toEmail;
    @NotBlank private String subject;
    @NotBlank private String body;
}
