package com.szymek.cgm.core.dexcom;

import lombok.Getter;

@Getter
public class DexcomException extends RuntimeException {

    private final String code;

    public DexcomException(String code, String message) {
        super(code + ": " + message);
        this.code = code;
    }

    public boolean isSessionProblem() {
        return code != null && code.startsWith("Session");
    }
}
