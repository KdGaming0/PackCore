package com.github.kd_gaming1.packcore.telemetry;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelemetryCatalogTest {

    @Test
    void parsesEntriesAndFiltersInstalled() {
        String json = """
                {
                  "mods": [
                    {
                      "modId": "example",
                      "name": "Example Mod",
                      "status": "opt_out",
                      "summary": "Stats",
                      "method": "config_edit",
                      "configPath": "config/example.json",
                      "key": "enabled",
                      "disabledValue": false
                    },
                    {
                      "modId": "odin",
                      "name": "Odin",
                      "status": "no_opt_out",
                      "summary": "Launch stats"
                    }
                  ]
                }
                """;
        TelemetryCatalog catalog = TelemetryCatalog.parse(json);
        assertEquals(2, catalog.entries().size());
        assertTrue(catalog.entries().get(0).canAutoToggle());
        assertFalse(catalog.entries().get(1).canAutoToggle());

        List<TelemetryCatalog.Entry> installed = catalog.filterInstalled(Set.of("odin"));
        assertEquals(1, installed.size());
        assertEquals("odin", installed.get(0).modId());
    }

    @Test
    void bundledDefaultCatalogLoadsCleanly() {
        TelemetryCatalog catalog = TelemetryCatalog.loadWithFallback(
                null,
                () -> TelemetryCatalog.class.getClassLoader()
                        .getResourceAsStream("assets/packcore/telemetry_mods.json")
        );
        assertEquals(8, catalog.entries().size());
        assertTrue(catalog.entries().stream().anyMatch(e -> e.modId().equals("skyocean")));
        assertTrue(catalog.entries().stream().anyMatch(e -> e.modId().equals("iconographic")));
        assertTrue(catalog.entries().stream().anyMatch(e -> e.modId().equals("odin")));
        assertTrue(catalog.entries().stream().anyMatch(e -> e.modId().equals("skinlayers3d")));
    }
}
