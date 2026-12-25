package br.com.digidatasistemas.starterPackage.controller.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import static br.com.digidatasistemas.starterPackage.constants.MessageConstants.MSG_TOKEN_INVALIDO;

public record RefreshRequest(@NotNull(message = MSG_TOKEN_INVALIDO)
        @Pattern(regexp = "[a-f0-9]{64}", message = MSG_TOKEN_INVALIDO) String refreshToken) {}
