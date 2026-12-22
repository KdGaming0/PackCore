package com.github.kd_gaming1.packcore.telemetry;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModDiffCalculatorTest {

    @Test
    void computesAddedAndDisabledAndIgnoresBuiltIns() {
        var diff = ModDiffCalculator.compute(
                List.of("sodium", "iris", "minecraft", "fabricloader", "java"),
                List.of("sodium", "lithium", "minecraft", "java")
        );
        assertEquals(List.of("iris"), diff.disabledBaseMods());
        assertEquals(List.of("lithium"), diff.addedMods());
    }

    @Test
    void returnsEmptyDiffWhenBaseListIsEmptyOrNull() {
        var emptyBase = ModDiffCalculator.compute(List.of(), List.of("sodium", "iris"));
        assertTrue(emptyBase.disabledBaseMods().isEmpty());
        assertTrue(emptyBase.addedMods().isEmpty());

        var nullBase = ModDiffCalculator.compute(null, List.of("sodium"));
        assertTrue(nullBase.disabledBaseMods().isEmpty());
        assertTrue(nullBase.addedMods().isEmpty());
    }

    @Test
    void loadBaseModsHandlesMissingAndValidFiles(@TempDir Path tempDir) throws Exception {
        assertTrue(ModDiffCalculator.loadBaseMods(tempDir.resolve("missing.json")).isEmpty());

        Path arrayFile = tempDir.resolve("array.json");
        Files.writeString(arrayFile, "[\"iris\", \"sodium\", \"minecraft\"]");
        assertEquals(List.of("iris", "sodium"), ModDiffCalculator.loadBaseMods(arrayFile));

        Path objectFile = tempDir.resolve("object.json");
        Files.writeString(objectFile, "{\"baseMods\": [\"b\", \"a\", \"fabricloader\"]}");
        assertEquals(List.of("a", "b"), ModDiffCalculator.loadBaseMods(objectFile));

        Path fullFile = tempDir.resolve("full.json");
        Files.writeString(fullFile, """
                {
                  "baseMods": ["sodium", "iris", "minecraft"],
                  "baseResourcePacks": ["FurfSky.zip", "PackFolder"],
                  "baseShaders": ["Complementary.zip"]
                }
                """);
        var content = ModDiffCalculator.loadBaseContent(fullFile);
        assertEquals(List.of("iris", "sodium"), content.baseMods());
        assertEquals(List.of("FurfSky.zip", "PackFolder"), content.baseResourcePacks());
        assertEquals(List.of("Complementary.zip"), content.baseShaders());
    }

    @Test
    void listInstalledPacksFiltersHiddenAndSidecarFiles(@TempDir Path tempDir) throws Exception {
        assertTrue(ModDiffCalculator.listInstalledPacks(tempDir.resolve("missing")).isEmpty());

        Files.writeString(tempDir.resolve("FurfSky.zip"), "zip");
        Files.writeString(tempDir.resolve("Complementary.zip.txt"), "cfg");
        Files.writeString(tempDir.resolve("OldPack.zip.disabled"), "disabled");
        Files.writeString(tempDir.resolve(".hidden.zip"), "hidden");
        Files.createDirectory(tempDir.resolve("UnzippedPack"));
        Files.createDirectory(tempDir.resolve(".hiddenDir"));

        assertEquals(List.of("FurfSky.zip", "UnzippedPack"), ModDiffCalculator.listInstalledPacks(tempDir));
    }

    @Test
    void computePackDiffDoesNotFilterBuiltInNames() {
        var diff = ModDiffCalculator.computePackDiff(
                List.of("minecraft", "BasePack.zip"),
                List.of("BasePack.zip", "ExtraPack.zip")
        );
        assertEquals(List.of("minecraft"), diff.disabledBaseMods());
        assertEquals(List.of("ExtraPack.zip"), diff.addedMods());
    }
}
