package dev.ecoplus.screens;

import dev.ecoplus.awareness.GameContextSnapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * First UI milestone for the ECO+ in-game assistant.
 *
 * <p>The chat surface is intentionally honest while no AI provider is
 * configured: submitted text stays on this screen and is not transmitted.</p>
 */
public final class AssistantScreen extends Screen {
    private static final int PANEL_BACKGROUND = 0xF20B1018;
    private static final int PANEL_BORDER = 0xFF283748;
    private static final int SURFACE = 0xE916202B;
    private static final int MUTED = 0xFF9BAABD;
    private static final int TEXT = 0xFFEAF1F8;
    private static final int ACCENT = 0xFF63C7B2;

    private final List<ChatMessage> messages = new ArrayList<>();
    private EditBox messageInput;
    private GameContextSnapshot context;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int chatX;
    private int chatY;
    private int chatWidth;
    private int chatBottom;
    private int sidebarX;
    private int sidebarWidth;

    public AssistantScreen() {
        super(Component.literal("ECO+ Assistant"));
        messages.add(new ChatMessage(
                "ECO+",
                "The assistant panel is ready. An AI provider has not been connected yet.",
                false
        ));
        messages.add(new ChatMessage(
                "SYSTEM",
                "Your local game context is shown on the right. It is not sent anywhere.",
                false
        ));
        context = GameContextSnapshot.capture(Minecraft.getInstance());
    }

    @Override
    protected void init() {
        panelWidth = Math.min(780, Math.max(280, width - 24));
        panelHeight = Math.min(500, Math.max(220, height - 24));
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;

        sidebarWidth = panelWidth >= 620 ? 205 : 0;
        chatX = panelX + 18;
        chatY = panelY + 74;
        chatWidth = panelWidth - (sidebarWidth > 0 ? sidebarWidth + 52 : 36);

        int inputY = panelY + panelHeight - 43;
        chatBottom = inputY - 12;

        if (sidebarWidth > 0) {
            sidebarX = panelX + panelWidth - sidebarWidth - 16;
            this.addRenderableWidget(Button.builder(
                    Component.literal("Refresh"),
                    button -> refreshContext()
            ).bounds(sidebarX + sidebarWidth - 76, panelY + 78, 68, 18).build());
        }

        messageInput = this.addRenderableWidget(new EditBox(
                this.font,
                panelX + 18,
                inputY,
                Math.max(110, panelWidth - 124),
                24,
                Component.literal("Message")
        ));
        messageInput.setMaxLength(256);
        messageInput.setHint(Component.literal("Ask about your world or economy..."));
        messageInput.setBordered(false);
        messageInput.setSuggestion("Ask about your inventory, prices, or surroundings...");
        this.setInitialFocus(messageInput);

        this.addRenderableWidget(Button.builder(
                Component.literal("Send"),
                button -> submitMessage()
        ).bounds(panelX + panelWidth - 88, inputY, 70, 24).build());
    }

    private void refreshContext() {
        context = GameContextSnapshot.capture(this.minecraft);
    }

    private void submitMessage() {
        if (messageInput == null) {
            return;
        }

        String text = messageInput.getValue().trim();
        if (text.isEmpty()) {
            return;
        }

        messages.add(new ChatMessage("YOU", text, true));
        messages.add(new ChatMessage(
                "ECO+ SYSTEM",
                "No AI provider is configured yet. Your message was not sent to a service.",
                false
        ));

        while (messages.size() > 40) {
            messages.remove(0);
        }

        messageInput.setValue("");
        this.setInitialFocus(messageInput);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if ((event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER)
                && messageInput != null
                && messageInput.isFocused()) {
            submitMessage();
            return true;
        }

        return super.keyPressed(event);
    }

    @Override
    public void tick() {
        super.tick();
        if (messageInput != null) {
            messageInput.tick();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);

        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, PANEL_BACKGROUND);
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + 2, ACCENT);
        graphics.fill(panelX, panelY + 56, panelX + panelWidth, panelY + 57, PANEL_BORDER);

        graphics.drawString(this.font, "ECO+  /  AI ASSISTANT", panelX + 18, panelY + 16, TEXT);
        graphics.drawString(
                this.font,
                "IN-GAME COMPANION  ·  READ-ONLY PREVIEW",
                panelX + 18,
                panelY + 34,
                MUTED
        );
        graphics.drawString(
                this.font,
                "AI NOT CONNECTED",
                panelX + panelWidth - this.font.width("AI NOT CONNECTED") - 18,
                panelY + 20,
                0xFFFFC779
        );

        graphics.fill(chatX, chatY, chatX + chatWidth, chatBottom, SURFACE);
        graphics.drawString(this.font, "CONVERSATION", chatX + 12, chatY + 10, MUTED);
        renderMessages(graphics);

        if (sidebarWidth > 0) {
            int sideTop = panelY + 66;
            int sideBottom = panelY + panelHeight - 56;
            graphics.fill(sidebarX, sideTop, sidebarX + sidebarWidth, sideBottom, SURFACE);
            graphics.drawString(this.font, "LIVE GAME CONTEXT", sidebarX + 10, sideTop + 12, ACCENT);

            List<String> lines = context.displayLines();
            int lineY = sideTop + 40;
            int maxY = sideBottom - 10;
            for (String line : lines) {
                if (lineY > maxY) {
                    break;
                }

                List<FormattedCharSequence> wrapped = this.font.split(
                        Component.literal(line),
                        sidebarWidth - 20
                );
                for (FormattedCharSequence wrappedLine : wrapped) {
                    if (lineY > maxY) {
                        break;
                    }
                    graphics.drawString(this.font, wrappedLine, sidebarX + 10, lineY, TEXT);
                    lineY += 11;
                }
                lineY += 3;
            }
        }

        int inputY = panelY + panelHeight - 43;
        graphics.fill(panelX + 16, inputY - 3, panelX + panelWidth - 100, inputY + 27, 0xFF111A24);
        graphics.drawString(
                this.font,
                "J opens this assistant · Change the key in Options > Controls",
                panelX + 18,
                panelY + panelHeight - 13,
                MUTED
        );

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderMessages(GuiGraphics graphics) {
        int y = chatY + 32;
        int maxY = chatBottom - 10;
        int start = Math.max(0, messages.size() - 10);

        graphics.enableScissor(chatX + 6, chatY + 28, chatX + chatWidth - 6, chatBottom - 6);
        for (int i = start; i < messages.size() && y < maxY; i++) {
            ChatMessage message = messages.get(i);
            int labelColor = message.user() ? ACCENT : MUTED;
            graphics.drawString(this.font, message.sender(), chatX + 12, y, labelColor);
            y += 13;

            List<FormattedCharSequence> wrapped = this.font.split(
                    Component.literal(message.text()),
                    chatWidth - 28
            );
            int renderedLines = 0;
            for (FormattedCharSequence line : wrapped) {
                if (y > maxY || renderedLines >= 3) {
                    break;
                }
                graphics.drawString(this.font, line, chatX + 12, y, TEXT);
                y += 11;
                renderedLines++;
            }
            y += 10;
        }
        graphics.disableScissor();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record ChatMessage(String sender, String text, boolean user) {
    }
}
