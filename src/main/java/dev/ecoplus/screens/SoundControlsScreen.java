package dev.ecoplus.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

/** Direct controls for Minecraft's existing client-side sound categories. */
public final class SoundControlsScreen extends Screen {
    private static final int PANEL = 0xF20B111A;
    private static final int TILE = 0xFF141F2B;
    private static final int BORDER = 0xFF29394A;
    private static final int TEXT = 0xFFEAF1F8;
    private static final int MUTED = 0xFF9BAABD;
    private static final int ACCENT = 0xFF63C7B2;

    private static final SoundSource[] SOURCES = {
            SoundSource.MASTER, SoundSource.MUSIC,
            SoundSource.RECORDS, SoundSource.WEATHER,
            SoundSource.BLOCKS, SoundSource.HOSTILE,
            SoundSource.NEUTRAL, SoundSource.PLAYERS,
            SoundSource.AMBIENT, SoundSource.VOICE,
            SoundSource.UI
    };

    private final Screen parent;
    private int left, top, panelWidth, panelHeight;
    private int viewportTop, viewportBottom, scrollOffset, columns, visibleRows;
    private static final int ROW_HEIGHT = 38;

    public SoundControlsScreen(Screen parent) {
        super(Component.literal("ECO+ Sound Controls"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        panelWidth = Math.max(280, Math.min(640, width - 24));
        panelHeight = Math.max(240, Math.min(460, height - 24));
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        columns = panelWidth >= 460 ? 2 : 1;
        viewportTop = top + 82;
        viewportBottom = top + panelHeight - 44;
        visibleRows = Math.max(1, (viewportBottom - viewportTop) / ROW_HEIGHT);
        int gap = 8;
        int cellWidth = (panelWidth - 36 - gap * (columns - 1)) / columns;
        int rowCount = (SOURCES.length + columns - 1) / columns;
        scrollOffset = Math.max(0, Math.min(scrollOffset, Math.max(0, rowCount - visibleRows)));

        for (int visibleRow = 0; visibleRow < visibleRows; visibleRow++) {
            int actualRow = scrollOffset + visibleRow;
            for (int col = 0; col < columns; col++) {
                int index = actualRow * columns + col;
                if (index >= SOURCES.length) break;
                SoundSource source = SOURCES[index];
                int x = left + 18 + col * (cellWidth + gap);
                int y = viewportTop + visibleRow * ROW_HEIGHT;
                addRenderableWidget(Button.builder(Component.literal("−"), b -> adjust(source, -0.1))
                        .bounds(x + cellWidth - 54, y + 6, 22, 20).build());
                addRenderableWidget(Button.builder(Component.literal("+"), b -> adjust(source, 0.1))
                        .bounds(x + cellWidth - 28, y + 6, 22, 20).build());
            }
        }

        addRenderableWidget(Button.builder(Component.literal("Reset all to 100%"), b -> {
            for (SoundSource source : SOURCES) {
                minecraft.options.getSoundSourceOptionInstance(source).set(1.0);
            }
            minecraft.options.save();
            init();
        }).bounds(left + 18, top + 52, 144, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> minecraft.setScreen(parent))
                .bounds(left + panelWidth - 82, top + panelHeight - 28, 64, 20).build());
    }

    private void adjust(SoundSource source, double delta) {
        var option = minecraft.options.getSoundSourceOptionInstance(source);
        double next = Math.max(0.0, Math.min(1.0, option.get() + delta));
        option.set(next);
        minecraft.options.save();
        init();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY,
                                 double horizontalAmount, double verticalAmount) {
        if (mouseX >= left && mouseX <= left + panelWidth
                && mouseY >= viewportTop && mouseY <= viewportBottom) {
            int rowCount = (SOURCES.length + columns - 1) / columns;
            int maxScroll = Math.max(0, rowCount - visibleRows);
            scrollOffset = Math.max(0, Math.min(maxScroll,
                    scrollOffset - (int) Math.signum(verticalAmount)));
            init();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        graphics.fill(left, top, left + panelWidth, top + 3, ACCENT);
        graphics.fill(left + 16, top + 76, left + panelWidth - 16, top + 77, BORDER);
        graphics.drawString(font, "ECO+  /  SOUND CONTROLS", left + 18, top + 18, TEXT);
        graphics.drawString(font, "Adjust Minecraft's local sound categories",
                left + 18, top + 36, MUTED);

        int gap = 8;
        int cellWidth = (panelWidth - 36 - gap * (columns - 1)) / columns;
        graphics.enableScissor(left + 10, viewportTop, left + panelWidth - 10, viewportBottom);
        for (int visibleRow = 0; visibleRow < visibleRows; visibleRow++) {
            int actualRow = scrollOffset + visibleRow;
            for (int col = 0; col < columns; col++) {
                int index = actualRow * columns + col;
                if (index >= SOURCES.length) break;
                SoundSource source = SOURCES[index];
                int x = left + 18 + col * (cellWidth + gap);
                int y = viewportTop + visibleRow * ROW_HEIGHT;
                double value = minecraft.options.getSoundSourceOptionInstance(source).get();
                graphics.fill(x, y, x + cellWidth, y + ROW_HEIGHT - 4, TILE);
                graphics.drawString(font, label(source), x + 8, y + 5, TEXT);
                graphics.drawString(font, Math.round(value * 100) + "%", x + 8, y + 20, ACCENT);
            }
        }
        graphics.disableScissor();

        int rowCount = (SOURCES.length + columns - 1) / columns;
        if (rowCount > visibleRows) {
            graphics.drawString(font, "Scroll for more categories",
                    left + 18, viewportBottom + 6, MUTED);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private static String label(SoundSource source) {
        return switch (source) {
            case MASTER -> "Master";
            case MUSIC -> "Music";
            case RECORDS -> "Jukebox / Note Blocks";
            case WEATHER -> "Weather";
            case BLOCKS -> "Blocks";
            case HOSTILE -> "Hostile";
            case NEUTRAL -> "Friendly";
            case PLAYERS -> "Players";
            case AMBIENT -> "Ambient";
            case VOICE -> "Voice";
            case UI -> "Interface";
        };
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
