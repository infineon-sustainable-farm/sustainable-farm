package com.infineonbit.sustainablefarm.modules.sitesecurity.config;

/**
 * Role of an operator in Site Security: an admin sees and changes everything; a user reads what
 * its permissions open, in its zones only.
 */
public enum SiteSecurityRole {
    ADMIN,
    USER
}
