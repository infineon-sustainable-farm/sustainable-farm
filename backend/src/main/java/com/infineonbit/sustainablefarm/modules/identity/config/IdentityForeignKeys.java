package com.infineonbit.sustainablefarm.modules.identity.config;

import com.infineonbit.sustainablefarm.core.schema.CrossModuleForeignKey;
import com.infineonbit.sustainablefarm.modules.staff.api.PersonDirectory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Foreign keys from identity to the people directory (ADR 0004, 0005), created by
 * {@code V7__identity_accounts_and_roles.sql}: an account and a module role belong to a person.
 */
@Configuration
public class IdentityForeignKeys {

    @Bean
    CrossModuleForeignKey userAccountPersonForeignKey() {
        return new CrossModuleForeignKey("fk_user_account_person", "user_account", "person_id",
                PersonDirectory.TABLE, PersonDirectory.KEY_COLUMN);
    }

    @Bean
    CrossModuleForeignKey moduleRoleAssignmentPersonForeignKey() {
        return new CrossModuleForeignKey("fk_module_role_assignment_person", "module_role_assignment", "person_id",
                PersonDirectory.TABLE, PersonDirectory.KEY_COLUMN);
    }
}
