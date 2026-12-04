package com.duoc.cursos.domain;

/** El adaptador HTTP traduce esta categoría; el servicio no construye respuestas HTTP. */
public final class BusinessException extends RuntimeException {
    private final BusinessError code;
    public BusinessException(BusinessError code, String message) {
        super(message);
        this.code = java.util.Objects.requireNonNull(code);
    }
    public BusinessError code() { return code; }
}
