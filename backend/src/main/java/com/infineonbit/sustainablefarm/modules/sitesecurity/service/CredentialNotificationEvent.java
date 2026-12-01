package com.infineonbit.sustainablefarm.modules.sitesecurity.service;

/** A credential was granted or revoked: its holder is told by email after the commit. */
public record CredentialNotificationEvent(Long credentialId, Type type) {

    public enum Type {
        GRANTED,
        REVOKED
    }
}
