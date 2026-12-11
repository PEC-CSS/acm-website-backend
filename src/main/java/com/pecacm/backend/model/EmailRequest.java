package com.pecacm.backend.model;

import com.pecacm.backend.constants.ErrorConstants;
import com.pecacm.backend.enums.Role;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class EmailRequest {
    @Nullable
    private Role role;
    @Nullable
    private List<@Email(message = ErrorConstants.CERTIFICATE_EMAIL_INVALID_MESSAGE) String> emails;
    @NotBlank(message = ErrorConstants.EMAIL_SUBJECT_REQUIRED)
    private String subject;
    @NotBlank(message = ErrorConstants.EMAIL_BODY_REQUIRED)
    private String body;
}
