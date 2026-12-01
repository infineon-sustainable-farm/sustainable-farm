package com.infineonbit.sustainablefarm.modules.producttransformation.integration.cropstorage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.infineonbit.sustainablefarm.modules.cropstorage.entity.OperationalStatus;
import com.infineonbit.sustainablefarm.modules.cropstorage.entity.StorageZone;
import com.infineonbit.sustainablefarm.modules.cropstorage.repository.StorageZoneRepository;
import com.infineonbit.sustainablefarm.modules.farm.support.SiteTestBlocks;
import com.infineonbit.sustainablefarm.modules.plants.VarietyCatalogTestData;
import com.infineonbit.sustainablefarm.modules.plants.repository.VarietyReferenceRepository;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * The crop storage endpoints of Product Transformation store a PT batch in Crop Storage in
 * process, through {@code cropstorage.api.StorageEntryPort}, and link the stored batch to the
 * PT batch it comes from.
 */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class CropStorageIntegrationApiTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private VarietyReferenceRepository varietyReferenceRepository;
    @Autowired
    private SiteTestBlocks siteTestBlocks;
    @Autowired
    private StorageZoneRepository storageZoneRepository;

    @Test
    void aStorageEntry_storesThePtBatch_andLinksIt() throws Exception {
        String code = ptBatch();
        StorageZone zone = zone("1000");

        mockMvc.perform(post("/api/product-transformation/crop-storage/entries").contentType(MediaType.APPLICATION_JSON)
                        .content(entry(code, zone.getZoneCode(), "120")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.batch_code").value(code))
                .andExpect(jsonPath("$.storage_location_id").value(zone.getZoneCode()))
                .andExpect(jsonPath("$.available_capacity_kg").value(880.0));

        Map<String, Object> stored = jdbc.queryForMap(
                "select c.variety_key, c.processing_batch_id, b.id as pt_id from crop_storage_batch c "
                        + "join batch b on b.code = c.batch_code where c.batch_code = ?", code);
        assertThat(stored.get("processing_batch_id")).isEqualTo(stored.get("pt_id"));
        assertThat(stored.get("variety_key")).isEqualTo("KENT");
    }

    @Test
    void aStorageEntry_overTheZoneCapacity_isA409() throws Exception {
        String code = ptBatch();
        StorageZone zone = zone("50");

        mockMvc.perform(post("/api/product-transformation/crop-storage/entries").contentType(MediaType.APPLICATION_JSON)
                        .content(entry(code, zone.getZoneCode(), "120")))
                .andExpect(status().isConflict());
    }

    @Test
    void anUnknownPtBatch_isA404() throws Exception {
        mockMvc.perform(post("/api/product-transformation/crop-storage/entries").contentType(MediaType.APPLICATION_JSON)
                        .content(entry("LOT-UNKNOWN-" + UUID.randomUUID(), null, "10")))
                .andExpect(status().isNotFound());
    }

    @Test
    void theCapacityCheck_answersWithoutWriting() throws Exception {
        StorageZone zone = zone("100");
        Integer before = jdbc.queryForObject("select count(*) from crop_storage_batch", Integer.class);

        mockMvc.perform(post("/api/product-transformation/crop-storage/entries/check-capacity")
                        .contentType(MediaType.APPLICATION_JSON).content(entry("ANY", zone.getZoneCode(), "80")))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));
        mockMvc.perform(post("/api/product-transformation/crop-storage/entries/check-capacity")
                        .contentType(MediaType.APPLICATION_JSON).content(entry("ANY", zone.getZoneCode(), "180")))
                .andExpect(status().isOk())
                .andExpect(content().string("false"));

        assertThat(jdbc.queryForObject("select count(*) from crop_storage_batch", Integer.class)).isEqualTo(before);
    }

    private String ptBatch() throws Exception {
        VarietyCatalogTestData.ensureDefaults(varietyReferenceRepository);
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String farm = "Storage Farm " + suffix;
        String block = "CS" + suffix;
        String code = "LOT-CS-" + suffix;
        siteTestBlocks.ensure(siteTestBlocks.newFarm(farm), block);
        mockMvc.perform(post("/api/product-transformation/batches").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"batchId": "%s", "harvestDate": "2026-11-01", "mangoVariety": "KENT",
                                 "harvestQuantityKg": 300, "farmId": "%s", "blockId": "%s"}
                                """.formatted(code, farm, block)))
                .andExpect(status().isCreated());
        return code;
    }

    private StorageZone zone(String capacityKg) {
        StorageZone zone = new StorageZone();
        zone.setZoneCode("Z-" + UUID.randomUUID().toString().substring(0, 8));
        zone.setName("Test cold room");
        zone.setCapacityKg(new BigDecimal(capacityKg));
        zone.setStatus(OperationalStatus.ACTIVE);
        return storageZoneRepository.save(zone);
    }

    private static String entry(String batchId, String zone, String kg) {
        return """
                {"batch_id": "%s", "dried_quantity_kg": %s, "product_stage": "DRIED", "storage_location_id": %s}
                """.formatted(batchId, kg, zone == null ? "null" : "\"" + zone + "\"");
    }
}
