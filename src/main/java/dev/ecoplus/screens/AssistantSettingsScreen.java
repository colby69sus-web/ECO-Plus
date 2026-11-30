package dev.ecoplus.screens;

import dev.ecoplus.config.AssistantConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * In-game settings screen. API secrets are never entered into this screen;
 * it only configures the environment-variable names that hold them.
 */
public final class AssistantSettingsScreen extends Screen {
    private static final int BACKGROUND = 0xF20B1018;
    private static final int MUTED = 0xFF9BAABD;
    private static final int TEXT = 0xFFEAF1F8;
    private static final int ACCENT = 0xFF63C7B2;

    private final Screen parent;
    private final AssistantConfig config;

    private EditBox providerInput;
    private EditBox endpointInput;
    private EditBox modelInput;
    private EditBox aiKeyEnvironmentInput;
    private EditBox donutKeyEnvironmentInput;
    private EditBox serverProfileInput;
    private String notice = "Settings are saved locally in config/ecoplus.json.";

    public AssistantSettingsScreen(Screen parent) {
        super(Component.literal("ECO+ Assistant Settings"));
        this.parent = parent;
        this.config = AssistantConfig.load();
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(560, Math.max(280, width - 16));
        int panelHeight = Math.min(440, Math.max(220, height - 16));
        int left = (width - panelWidth) / 2;
        int top = (height - panelHeight) / 2;
        int fieldWidth = panelWidth - 40;
        int fieldX = left + 20;
        int row = top + 62;

        providerInput = addField(fieldX, row, fieldWidth, "ollama or openai-compatible", config.provider);
        endpointInput = addField(fieldX, row + 34, fieldWidth, "AI endpoint URL", config.endpoint);
        modelInput = addField(fieldX, row + 68, fieldWidth, "Model identifier", config.model);
        aiKeyEnvironmentInput = addField(
                fieldX, row + 102, fieldWidth,
                "AI API key environment-variable name",
                config.apiKeyEnvironmentVariable
        );
        donutKeyEnvironmentInput = addField(
                fieldX, row + 136, fieldWidth,
                "DonutSMP API key environment-variable name",
                config.donutApiKeyEnvironmentVariable
        );
        serverProfileInput = addField(
                fieldX, row + 170, fieldWidth,
                "auto, generic or donutsmp",
                config.serverProfile
        );

        this.addRenderableWidget(Button.builder(
                contextSharingLabel(),
                button -> {
                    config.allowOnlineGameContext = !config.allowOnlineGameContext;
                    button.setMessage(contextSharingLabel());
                }
        ).bounds(fieldX, row + 202, fieldWidth, 22).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Clear local chat history"),
                button -> {
                    AssistantScreen.clearConversation();
                    notice = "Saved conversation history cleared.";
                }
        ).bounds(fieldX, row + 228, fieldWidth, 20).build());

        int bottomY = top + panelHeight - 30;
        this.addRenderableWidget(Button.builder(
                Component.literal("Save settings"),
                button -> saveSettings()
        ).bounds(fieldX + fieldWidth - 190, bottomY, 90, 22).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Back"),
                button -> this.minecraft.setScreen(parent)
        ).bounds(fieldX + fieldWidth - 90, bottomY, 90, 22).build());
    }

    private EditBox addField(int x, int y, int fieldWidth, String hint, String value) {
        EditBox field = this.addRenderableWidget(new EditBox(
                this.font, x, y, fieldWidth, 20, Component.literal(hint)
        ));
        field.setMaxLength(256);
        field.setValue(value == null ? "" : value);
        field.setHint(Component.literal(hint));
        return field;
    }

    private Component contextSharingLabel() {
        return Component.literal(
                "Remote game-context sharing: "
                        + (config.allowOnlineGameContext ? "ON" : "OFF")
        );
    }

    private void saveSettings() {
        config.provider = providerInput.getValue().trim();
        config.endpoint = endpointInput.getValue().trim();
        config.model = modelInput.getValue().trim();
        config.apiKeyEnvironmentVariable = aiKeyEnvironmentInput.getValue().trim();
        config.donutApiKeyEnvironmentVariable = donutKeyEnvironmentInput.getValue().trim();
        config.serverProfile = serverProfileInput.getValue().trim();

        try {
            config.save();
            notice = "Settings saved. Changes apply to the next assistant request.";
        } catch (RuntimeException exception) {
            notice = exception.getMessage() == null
                    ? "Could not save settings."
                    : exception.getMessage();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        int panelWidth = Math.min(560, Math.max(280, width - 16));
        int panelHeight = Math.min(440, Math.max(220, height - 16));
        int left = (width - panelWidth) / 2;
        int top = (height - panelHeight) / 2;
        int row = top + 62;

        graphics.fill(left, top, left + panelWidth, top + panelHeight, BACKGROUND);
        graphics.fill(left, top, left + panelWidth, top + 2, ACCENT);
        graphics.drawString(this.font, "ECO+  /  ASSISTANT SETTINGS", left + 20, top + 16, TEXT);
        graphics.drawString(
                this.font,
                "Provider, endpoint, model and server profile",
                left + 20,
                top + 34,
                MUTED
        );

        drawLabel(graphics, "AI provider", left + 20, row - 12);
        drawLabel(graphics, "Endpoint", left + 20, row + 24);
        drawLabel(graphics, "Model", left + 20, row + 58);
        drawLabel(graphics, "AI key environment variable (name only)", left + 20, row + 92);
        drawLabel(graphics, "DonutSMP key environment variable (name only)", left + 20, row + 126);
        drawLabel(graphics, "Server profile: auto / generic / donutsmp", left + 20, row + 160);

        graphics.drawString(
                this.font,
                "Remote AI receives your typed conversation. Game context is only shared when enabled.",
                left + 20,
                row + 252,
                MUTED
        );
        graphics.drawString(
                this.font,
                notice,
                left + 20,
                top + panelHeight - 18,
                notice.startsWith("Could not") ? 0xFFFF8080 : ACCENT
        );

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawLabel(GuiGraphics graphics, String text, int x, int y) {
        graphics.drawString(this.font, text, x, y, MUTED);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
