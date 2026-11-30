package dev.ecoplus.hud;

import dev.ecoplus.economy.EconomyWorkspace;
import dev.ecoplus.features.FeatureDataStore;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Lightweight, read-only economy overlay using the current Fabric HUD API. */
public final class EconomyHudRenderer {
    private static boolean registered;

    private EconomyHudRenderer() { }

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("ecoplus", "economy_hud"),
                (graphics, tickCounter) -> render(graphics)
        );
    }

    private static void render(net.minecraft.client.gui.GuiGraphics graphics) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;
        FeatureDataStore data = FeatureDataStore.get();
        if (!data.economyHudEnabled || !data.isFeatureEnabled("custom-economy-hud")) return;

        int width = client.getWindow().getGuiScaledWidth();
        int height = client.getWindow().getGuiScaledHeight();
        int boxWidth = 188;
        int boxHeight = 48;
        int x = Math.max(0, Math.min(data.economyHudX, Math.max(0, width - boxWidth)));
        int y = Math.max(0, Math.min(data.economyHudY, Math.max(0, height - boxHeight)));

        graphics.fill(x, y, x + boxWidth, y + boxHeight, 0xD9101822);
        graphics.fill(x, y, x + 2, y + boxHeight, 0xFF63C7B2);
        graphics.drawString(client.font, "ECO+  /  ECONOMY", x + 9, y + 6, 0xFFEAF1F8);

        String itemId = data.economyHudItemId == null ? "" : data.economyHudItemId.trim();
        if (!itemId.isBlank()) {
            var quote = EconomyWorkspace.get().latest(itemId);
            String line = quote.map(value -> value.displayName() + "  $"
                            + value.unitPrice().toPlainString() + " / item")
                    .orElse("No saved price for " + itemId);
            graphics.drawString(client.font, shorten(line, 28), x + 9, y + 20, 0xFF9BAABD);
        } else {
            graphics.drawString(client.font, "Saved price records: "
                    + EconomyWorkspace.get().quoteCount(), x + 9, y + 20, 0xFF9BAABD);
        }
        graphics.drawString(client.font, "Verified farming: $"
                + data.farmingRevenue.toPlainString(), x + 9, y + 34, 0xFF80D8A0);
    }

    private static String shorten(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) return text == null ? "" : text;
        return text.substring(0, Math.max(0, maxLength - 3)) + "...";
    }
}
