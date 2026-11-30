package com.infineonbit.sustainablefarm.modules.sitesecurity.config;

import com.infineonbit.sustainablefarm.modules.sitesecurity.entity.ZoneEntity;
import com.infineonbit.sustainablefarm.modules.sitesecurity.repository.ZoneRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Zones are reference data, needed in every environment: a credential cannot
 * be created without them. Existing zones are never overwritten.
 */
@Component
@Profile("!sitesecurity-disable-reference-data")
@RequiredArgsConstructor
public class SiteSecurityReferenceDataSeeder implements CommandLineRunner {

    private final ZoneRepository zoneRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (zoneRepository.count() > 0) {
            return;
        }
        zoneRepository.saveAll(List.of(
                new ZoneEntity("open", "Open Zone", "Visitor-facing areas", "Open Access",
                        "Public access areas including farm shop, main drive, and visitor center.",
                        List.of("No clearance needed", "Visitor check-in recommended")),
                new ZoneEntity("controlled", "Controlled Zone", "Operational farm grounds", "Monitored",
                        "Active farming zones including barns, storage sheds, and equipment yards.",
                        List.of("Staff or escorted visitor pass", "Safety briefing completed")),
                new ZoneEntity("restricted", "Restricted Zone", "Processing & chemical storage", "Protected",
                        "High-value equipment, product transformation, and hazardous chemical stores.",
                        List.of("Level 3 badge clearance", "Dual-custody access protocol")),
                new ZoneEntity("critical", "Critical Zone", "Server, power & water control", "Locked Down",
                        "Infrastructure backbone: primary power distribution, main water valves, and security control room.",
                        List.of("Level 4 clearance + biometric", "Security escort required", "Continuous audit logging"))));
    }
}
