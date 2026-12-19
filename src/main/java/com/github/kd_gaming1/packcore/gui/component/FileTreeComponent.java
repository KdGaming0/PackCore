package com.github.kd_gaming1.packcore.gui.component;

import com.daqem.uilib.api.widget.IWidget;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.widget.ScrollContainerWidget;
import com.github.kd_gaming1.packcore.gui.util.GuiColors;
import com.github.kd_gaming1.packcore.gui.util.GuiHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractContainerWidget;
//? if >=26.1 {
import net.minecraft.client.gui.components.AbstractScrollArea;
//?} else {

 //?}
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenDirection;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Scrollable file tree with expandable directories and selectable files.
 */
public class FileTreeComponent extends EmptyComponent {

    private static final int ROW_HEIGHT = 16;
    private static final int INDENT_WIDTH = 12;
    private static final int SCROLL_BAR_ROOM = 8;

    private static final int COLOR_CHECKBOX_BORDER = 0xFF555555;

    private final FileTreeNode root;
    private ScrollContainerWidget scrollContainer;
    private Runnable onSelectionChanged;

    public FileTreeComponent(int x, int y, int width, int height, FileTreeNode root) {
        super(x, y, width, height);
        this.root = root;
        build();
    }

    private void build() {
        double savedScroll = scrollContainer != null ? scrollContainer.scrollAmount() : 0;
        clearComponents();

        List<VisibleNode> visibleNodes = new ArrayList<>();
        collectVisible(root, 0, visibleNodes);

        int rowWidth = getWidth() - SCROLL_BAR_ROOM;
        EmptyComponent rows = new EmptyComponent(0, 0, rowWidth, visibleNodes.size() * ROW_HEIGHT);

        int nodeY = 0;
        for (VisibleNode visibleNode : visibleNodes) {
            //? if >=26.1 {
            rows.addWidget(new FileTreeRowWidget(0, nodeY, rowWidth, ROW_HEIGHT, visibleNode.node, visibleNode.depth,
                    new AbstractScrollArea.ScrollbarSettings(
                            Identifier.fromNamespaceAndPath("minecraft", "widget/scroller"),
                            null,
                            Identifier.fromNamespaceAndPath("minecraft", "widget/scroller_background"),
                            0, 0, 0, false
                    )
            ));
            //?} else {
            /*rows.addWidget(new FileTreeRowWidget(0, nodeY, rowWidth, ROW_HEIGHT, visibleNode.node, visibleNode.depth));
             *///?}
            nodeY += ROW_HEIGHT;
        }

        scrollContainer = new ScrollContainerWidget(getWidth(), getHeight());
        scrollContainer.addComponent(rows);
        scrollContainer.setScrollAmount(savedScroll);

        EmptyComponent wrapper = new EmptyComponent(0, 0, getWidth(), getHeight());
        wrapper.addWidget(scrollContainer);
        addComponent(wrapper);
        updateParentPosition(getParentX(), getParentY(), getWidth(), getHeight());
    }

    private void collectVisible(FileTreeNode node, int depth, List<VisibleNode> result) {
        for (FileTreeNode child : node.children()) {
            result.add(new VisibleNode(child, depth));
            if (child.isDirectory() && child.isExpanded()) {
                collectVisible(child, depth + 1, result);
            }
        }
    }

    public List<String> getSelectedPaths() {
        return root.collectSelectedPaths();
    }

    public int getTotalFileCount() {
        return countFiles(root);
    }

    private static int countFiles(FileTreeNode node) {
        if (!node.isDirectory()) return 1;
        int total = 0;
        for (FileTreeNode child : node.children()) {
            total += countFiles(child);
        }
        return total;
    }

    public void setOnSelectionChanged(Runnable callback) {
        this.onSelectionChanged = callback;
    }

    private record VisibleNode(FileTreeNode node, int depth) {}

    private class FileTreeRowWidget extends AbstractContainerWidget implements IWidget {

        private final FileTreeNode node;
        private final int depth;
        private String cachedLabel;
        private int cachedMaxTextW = -1;
        private boolean cachedExpanded;

        //? if >=26.1 {
        FileTreeRowWidget(int x, int y, int width, int height, FileTreeNode node, int depth, AbstractScrollArea.ScrollbarSettings scrollbarSettings) {
            super(x, y, width, height, Component.empty(), scrollbarSettings);
            //?} else {
        /*FileTreeRowWidget(int x, int y, int width, int height, FileTreeNode node, int depth) {
            super(x, y, width, height, Component.empty());
        *///?}
            this.node = node;
            this.depth = depth;
        }

        //? if >=26.1 {
        @Override
        protected void extractWidgetRenderState(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            //?} else {
        /*@Override
        protected void renderWidget(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        *///?}
            var font = Minecraft.getInstance().font;
            int x = getX();
            int y = getY();
            int width = getWidth();
            int height = getHeight();

            int indent = INDENT_WIDTH * depth + 4;
            int checkboxSize = 8;
            int checkboxX = x + indent;
            int checkboxY = y + (height - checkboxSize) / 2;
            int textY = y + (height - font.lineHeight) / 2;

            if (isHovered()) {
                graphics.fill(x, y, x + width, y + height, GuiColors.ROW_BACKGROUND);
            }

            GuiHelper.drawBorder(graphics, checkboxX, checkboxY, checkboxSize, checkboxSize, COLOR_CHECKBOX_BORDER);

            int textX = checkboxX + checkboxSize + 3;
            int maxTextW = Math.max(0, (x + width) - textX - 4);

            if (node.isDirectory()) {
                boolean allSelected = node.isAllSelected();
                boolean anySelected = node.isAnySelected();

                if (allSelected) {
                    graphics.fill(checkboxX + 1, checkboxY + 1, checkboxX + checkboxSize - 1, checkboxY + checkboxSize - 1, GuiColors.ACCENT);
                } else if (anySelected) {
                    graphics.fill(checkboxX + 2, checkboxY + 2, checkboxX + checkboxSize - 2, checkboxY + checkboxSize - 2, GuiColors.ACCENT);
                }

                boolean expanded = node.isExpanded();
                if (cachedLabel == null || maxTextW != cachedMaxTextW || expanded != cachedExpanded) {
                    String prefix = expanded ? "v " : "> ";
                    cachedLabel = font.plainSubstrByWidth(prefix + node.name(), maxTextW);
                    cachedMaxTextW = maxTextW;
                    cachedExpanded = expanded;
                }
                //? if >=26.1 {
                graphics.text(font, cachedLabel, textX, textY, GuiColors.NAME_DEFAULT, false);
                //?} else {
                /*graphics.drawString(font, cachedLabel, textX, textY, GuiColors.NAME_DEFAULT, false);
                 *///?}
            } else {
                if (node.isSelected()) {
                    graphics.fill(checkboxX + 1, checkboxY + 1, checkboxX + checkboxSize - 1, checkboxY + checkboxSize - 1, GuiColors.ACCENT);
                }

                int textColor = node.isSelected() ? GuiColors.TEXT_PRIMARY : GuiColors.TEXT_SECONDARY;
                if (cachedLabel == null || maxTextW != cachedMaxTextW) {
                    cachedLabel = font.plainSubstrByWidth(node.name(), maxTextW);
                    cachedMaxTextW = maxTextW;
                }
                //? if >=26.1 {
                graphics.text(font, cachedLabel, textX, textY, textColor, false);
                //?} else {
                /*graphics.drawString(font, cachedLabel, textX, textY, textColor, false);
                 *///?}
            }
        }

        @Override
        public boolean mouseClicked(@NotNull MouseButtonEvent event, boolean bl) {
            if (!isValidClickButton(event.buttonInfo()) || !isMouseOver(event.x(), event.y())) {
                return false;
            }

            int indent = INDENT_WIDTH * depth + 4;
            int checkboxX = getX() + indent;
            int checkboxSize = 8;

            if (node.isDirectory()) {
                if (event.x() >= checkboxX - 2 && event.x() < checkboxX + checkboxSize + 2) {
                    node.setSelectedRecursive(!node.isAllSelected());
                    if (onSelectionChanged != null) onSelectionChanged.run();
                } else {
                    node.setExpanded(!node.isExpanded());
                    FileTreeComponent.this.build();
                }
            } else {
                node.setSelected(!node.isSelected());
                if (onSelectionChanged != null) onSelectionChanged.run();
            }

            return true;
        }

        @Override
        protected int contentHeight() {
            return 0;
        }

        @Override
        protected double scrollRate() {
            return 0;
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput output) {}

        @Override
        public @NotNull ScreenRectangle getBorderForArrowNavigation(@NotNull ScreenDirection direction) {
            return getRectangle();
        }

        @Override
        public @NotNull List<? extends GuiEventListener> children() {
            return List.of();
        }

        @Override
        public @NotNull Collection<? extends net.minecraft.client.gui.narration.NarratableEntry> getNarratables() {
            return List.of();
        }
    }
}