package com.escala.authservice.service;

/** A escala, o ciclo ou o dia mudou depois da previa confirmada pelo gestor (FR-005). */
public class PublicationPreviewStaleException extends RuntimeException {
    public PublicationPreviewStaleException() {
        super("A escala mudou depois da previa. Confira os novos numeros antes de publicar.");
    }
}
