package com.infineonbit.sustainablefarm.modules.producttransformation.config;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Aligns the Product Transformation demo roles with the module catalog (issue #118), in the
 * {@code dev} profile only. The shared demo data set, {@code seed/demo-data.sql}, is loaded after
 * the migrations and still grants the former {@code EDITOR} role of this module; the catalog now
 * offers {@code VIEWER}, {@code OPERATOR}, {@code QC_INSPECTOR}, {@code AUDITOR} and
 * {@code SUPERVISOR}, and a stored role it does not offer is ignored. This runner keeps the demo
 * people who had {@code EDITOR} (every write) by moving them to the equivalent {@code SUPERVISOR}
 * role. The V9 migration does the same for an existing database before the shared data set runs.
 *
 * <p>It runs after {@code core.config.DemoDataSeeder}, which inserts the legacy rows, and only
 * when such a row exists: a restart, or a database already corrected by hand, does nothing.</p>
 */
@Component
@Profile("dev")
@Order(Ordered.LOWEST_PRECEDENCE)
public class ProductTransformationDemoDataSeeder implements ApplicationRunner {

    /** The Product Transformation demo role alignment script. */
    public static final Resource SCRIPT = new ClassPathResource("seed/producttransformation-demo-data.sql");

    private static final String LEGACY_EDITORS = "SELECT count(*) FROM module_role_assignment "
            + "WHERE module = 'producttransformation' AND role = 'EDITOR'";

    private static final Logger log = LoggerFactory.getLogger(ProductTransformationDemoDataSeeder.class);

    private final DataSource dataSource;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;

    public ProductTransformationDemoDataSeeder(DataSource dataSource, PlatformTransactionManager transactionManager) {
        this.dataSource = dataSource;
        this.jdbc = new JdbcTemplate(dataSource);
        this.transaction = new TransactionTemplate(transactionManager);
    }

    @Override
    public void run(ApplicationArguments args) {
        Integer legacy = transaction.execute(status -> jdbc.queryForObject(LEGACY_EDITORS, Integer.class));
        if (legacy == null || legacy == 0) {
            return;
        }
        transaction.execute(status -> {
            new ResourceDatabasePopulator(SCRIPT).execute(dataSource);
            return null;
        });
        log.info("Product Transformation demo roles aligned ({} legacy EDITOR row(s) moved to SUPERVISOR)", legacy);
    }
}
