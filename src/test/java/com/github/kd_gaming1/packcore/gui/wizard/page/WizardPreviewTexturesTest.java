package com.github.kd_gaming1.packcore.gui.wizard.page;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Previews are drawn straight from their files, so they must exist, and must stay out of
 * {@code textures/gui/sprites/}, where Minecraft would also stitch them into the shared GUI atlas.
 */
class WizardPreviewTexturesTest {

    private static List<Identifier> previews() {
        return Stream.of(
                TabDesignPage.TabDesignOption.all().stream().map(TabDesignPage.TabDesignOption::previewTexture),
                MainMenuDesignPage.MenuDesignOption.all().stream().map(MainMenuDesignPage.MenuDesignOption::previewTexture),
                ItemBackgroundPage.ItemBackgroundOption.all().stream().map(ItemBackgroundPage.ItemBackgroundOption::previewTexture),
                IconographicPage.IconographicOption.all().stream().map(IconographicPage.IconographicOption::previewTexture),
                StorageDesignPage.StorageDesignOption.all().stream().map(StorageDesignPage.StorageDesignOption::previewTexture),
                DungeonRoutesPage.DungeonRoutesOption.all().stream().map(DungeonRoutesPage.DungeonRoutesOption::previewTexture),
                SwordBlockPage.SwordBlockOption.all().stream().map(SwordBlockPage.SwordBlockOption::previewTexture)
        ).flatMap(s -> s).toList();
    }

    private static URL resource(String path) {
        return WizardPreviewTexturesTest.class.getResource("/assets/" + path);
    }

    @Test
    void everyPreviewExists() {
        List<Identifier> previews = previews();
        assertEquals(16, previews.size());
        for (Identifier id : previews) {
            assertNotNull(resource(id.getNamespace() + "/" + id.getPath()), () -> "Missing texture " + id);
        }
    }

    @Test
    void noPreviewIsStitchedIntoTheGuiAtlas() throws Exception {
        URL sprites = resource("packcore/textures/gui/sprites");
        assertNotNull(sprites);
        try (Stream<Path> files = Files.walk(Path.of(sprites.toURI()))) {
            List<Path> stray = files.filter(p -> p.toString().contains("_preview")).toList();
            assertTrue(stray.isEmpty(), () -> "Previews in the GUI atlas: " + stray);
        }
    }
}
