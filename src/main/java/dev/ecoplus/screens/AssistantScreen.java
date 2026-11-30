package dev.ecoplus.screens;

import dev.ecoplus.ai.AIMessage;
import dev.ecoplus.ai.AssistantService;
import dev.ecoplus.awareness.GameContextSnapshot;
import dev.ecoplus.storage.AssistantHistoryStore;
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
import java.util.concurrent.CompletionException;

/**
 * In-game ECO+ assistant chat. Provider requests run asynchronously so
 * network/model latency never blocks Minecraft's render or tick thread.
 */
public final class AssistantScreen extends Screen {
    private static final int PANEL_BACKGROUND = 0xF20B1018;
    private static final int PANEL_BORDER = 0xFF283748;
    private static final int SURFACE = 0xE916202B;
    private static final int MUTED = 0xFF9BAABD;
    private static final int TEXT = 0xFFEAF1F8;
    private static final int ACCENT = 0xFF63C7B2;
    private static final int WARNING = 0xFFFFC779;
    private static final List<ChatMessage> HISTORY = loadHistory();

    private String providerLabel;
    private String privacyLabel;
    private EditBox messageInput;
    private GameContextSnapshot context;
    private boolean waiting;
    private String status = "Ready";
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

    public AssistantScreen(GameContextSnapshot initialContext) {
        super(Component.literal("ECO+ Assistant"));
        this.context = initialContext == null
                ? GameContextSnapshot.capture(Minecraft.getInstance())
                : initialContext;
        if (HISTORY.isEmpty()) {
            HISTORY.add(new ChatMessage(
                    "ECO+",
                    "Assistant online. Ask about your inventory, surroundings or server economy.",
                    false
            ));
            HISTORY.add(new ChatMessage(
                    "PRIVACY",
                    "Conversation history is stored locally. Remote game context sharing is controlled in ECO+ settings.",
                    false
            ));
            persistHistory();
        }
    }

    @Override
    protected void init() {
        providerLabel = AssistantService.providerLabel();
        privacyLabel = AssistantService.privacyLabel();

        panelWidth = Math.min(920, Math.max(300, width - 24));
        panelHeight = Math.min(560, Math.max(240, height - 24));
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;

        this.addRenderableWidget(Button.builder(
                Component.literal("Settings"),
                button -> this.minecraft.setScreen(new AssistantSettingsScreen(this))
        ).bounds(panelX + panelWidth - 92, panelY + 12, 74, 22).build());

        sidebarWidth = panelWidth >= 700 ? 230 : 0;
        chatX = panelX + 18;
        chatY = panelY + 76;
        chatWidth = panelWidth - (sidebarWidth > 0 ? sidebarWidth + 52 : 36);

        int inputY = panelY + panelHeight - 48;
        chatBottom = inputY - 14;

        if (sidebarWidth > 0) {
            sidebarX = panelX + panelWidth - sidebarWidth - 16;
            this.addRenderableWidget(Button.builder(
                    Component.literal("Refresh player context"),
                    button -> refreshContext()
            ).bounds(sidebarX + 8, panelY + panelHeight - 78, sidebarWidth - 16, 20).build());
        }

        messageInput = this.addRenderableWidget(new EditBox(
                this.font,
                panelX + 18,
                inputY,
                Math.max(130, panelWidth - 126),
                28,
                Component.literal("Message")
        ));
        messageInput.setMaxLength(1000);
        messageInput.setHint(Component.literal("Ask ECO+ about your game..."));
        messageInput.setBordered(false);
        this.setInitialFocus(messageInput);

        this.addRenderableWidget(Button.builder(
                Component.literal("Send"),
                button -> submitMessage()
        ).bounds(panelX + panelWidth - 92, inputY, 74, 28).build());
    }

    private void refreshContext() {
        String previousScreen = context == null ? "In-game HUD" : context.observedScreen();
        context = GameContextSnapshot.capture(this.minecraft, previousScreen);
        status = "Game context refreshed";
    }

    private void submitMessage() {
        if (messageInput == null || waiting) {
            return;
        }

        String text = messageInput.getValue().trim();
        if (text.isEmpty()) {
            return;
        }

        HISTORY.add(new ChatMessage("YOU", text, true));
        trimHistory();
        messageInput.setValue("");
        waiting = true;
        status = "Thinking with " + providerLabel;

        List<AIMessage> conversation = HISTORY.stream()
                .filter(message -> message.user() || message.assistant())
                .map(message -> new AIMessage(
                        message.user() ? "user" : "assistant",
                        message.text()
                ))
                .toList();

        Minecraft client = this.minecraft;
        AssistantService.ask(text, context, conversation).whenComplete((answer, error) ->
                client.execute(() -> {
                    // Keep the result even if the player closed the screen while
                    // the provider was working. HISTORY is session-wide.
                    if (error != null) {
                        HISTORY.add(new ChatMessage(
                                "ECO+ ERROR",
                                readableError(error),
                                false
                        ));
                    } else {
                        HISTORY.add(new ChatMessage("ECO+", answer, false, true));
                    }
                    trimHistory();

                    // Only update widgets/status when this screen is still active.
                    if (client.screen == this) {
                        waiting = false;
                        status = error == null ? "Response received" : "Provider unavailable";
                        if (messageInput != null) {
                            this.setInitialFocus(messageInput);
                        }
                    }
                })
        );
        this.setInitialFocus(messageInput);
    }

    private static String readableError(Throwable error) {
        Throwable cause = error;
        while ((cause instanceof CompletionException) && cause.getCause() != null) {
            cause = cause.getCause();
        }

        String message = cause.getMessage();
        if (message == null || message.isBlank()) {
            return "The provider request failed. Check the ECO+ config and provider status.";
        }
        if (message.contains("localhost") || message.contains("ConnectException")) {
            return "Could not connect to local Ollama. Start Ollama and check the endpoint/model in config/ecoplus.json.";
        }
        return message;
    }

    private static List<ChatMessage> loadHistory() {
        return AssistantHistoryStore.load().stream()
                .map(entry -> new ChatMessage(
                        entry.sender,
                        entry.text,
                        entry.user,
                        entry.assistant
                ))
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }

    private static void persistHistory() {
        AssistantHistoryStore.save(HISTORY.stream()
                .map(message -> new AssistantHistoryStore.Entry(
                        message.sender(),
                        message.text(),
                        message.user(),
                        message.assistant()
                ))
                .toList());
    }

    public static void clearConversation() {
        HISTORY.clear();
        HISTORY.add(new ChatMessage(
                "ECO+",
                "Assistant online. Ask about your inventory, surroundings or server economy.",
                false
        ));
        HISTORY.add(new ChatMessage(
                "PRIVACY",
                "Conversation history is stored locally. Remote game context sharing is controlled in ECO+ settings.",
                false
        ));
        persistHistory();
    }

    private static void trimHistory() {
        while (HISTORY.size() > 60) {
            HISTORY.remove(0);
        }
        persistHistory();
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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);

        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, PANEL_BACKGROUND);
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + 2, ACCENT);
        graphics.fill(panelX, panelY + 58, panelX + panelWidth, panelY + 59, PANEL_BORDER);

        graphics.drawString(this.font, "ECO+  /  AI ASSISTANT", panelX + 18, panelY + 16, TEXT);
        graphics.drawString(
                this.font,
                "GAME-AWARE CHAT  ·  READ-ONLY",
                panelX + 18,
                panelY + 36,
                MUTED
        );

        graphics.drawString(this.font, providerLabel, panelX + 18, panelY + 47, ACCENT);
        graphics.drawString(
                this.font,
                status,
                panelX + panelWidth - this.font.width(status) - 18,
                panelY + 47,
                waiting ? WARNING : MUTED
        );

        graphics.fill(chatX, chatY, chatX + chatWidth, chatBottom, SURFACE);
        graphics.drawString(this.font, "CONVERSATION", chatX + 12, chatY + 10, MUTED);
        renderMessages(graphics);

        if (sidebarWidth > 0) {
            int sideTop = panelY + 66;
            int sideBottom = panelY + panelHeight - 90;
            graphics.fill(sidebarX, sideTop, sidebarX + sidebarWidth, sideBottom, SURFACE);
            graphics.drawString(this.font, "GAME CONTEXT SNAPSHOT", sidebarX + 10, sideTop + 12, ACCENT);

            List<String> lines = context.displayLines();
            int lineY = sideTop + 32;
            int maxY = sideBottom - 10;
            graphics.enableScissor(sidebarX + 6, sideTop + 30,
                    sidebarX + sidebarWidth - 6, sideBottom - 6);
            for (String line : lines) {
                if (lineY > maxY) break;
                List<FormattedCharSequence> wrapped = this.font.split(
                        Component.literal(line),
                        sidebarWidth - 20
                );
                for (FormattedCharSequence wrappedLine : wrapped) {
                    if (lineY > maxY) break;
                    graphics.drawString(this.font, wrappedLine, sidebarX + 10, lineY, TEXT);
                    lineY += 11;
                }
                lineY += 2;
            }
            graphics.disableScissor();

            graphics.drawString(
                    this.font,
                    privacyLabel,
                    sidebarX + 10,
                    sideBottom + 10,
                    MUTED
            );
        }

        int inputY = panelY + panelHeight - 48;
        graphics.fill(panelX + 16, inputY - 4, panelX + panelWidth - 104, inputY + 32, 0xFF111A24);
        graphics.drawString(
                this.font,
                "J opens · Esc closes · Rebind in Options > Controls · No automatic commands or trades",
                panelX + 18,
                panelY + panelHeight - 13,
                MUTED
        );

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderMessages(GuiGraphics graphics) {
        int y = chatY + 32;
        int maxY = chatBottom - 10;
        int start = Math.max(0, HISTORY.size() - 12);

        graphics.enableScissor(chatX + 6, chatY + 28, chatX + chatWidth - 6, chatBottom - 6);
        for (int i = start; i < HISTORY.size() && y < maxY; i++) {
            ChatMessage message = HISTORY.get(i);
            int labelColor = message.user() ? ACCENT : message.assistant() ? TEXT : MUTED;
            graphics.drawString(this.font, message.sender(), chatX + 12, y, labelColor);
            y += 13;

            List<FormattedCharSequence> wrapped = this.font.split(
                    Component.literal(message.text()),
                    chatWidth - 28
            );
            int renderedLines = 0;
            for (FormattedCharSequence line : wrapped) {
                if (y > maxY || renderedLines >= 4) break;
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

    private record ChatMessage(String sender, String text, boolean user, boolean assistant) {
        private ChatMessage(String sender, String text, boolean user) {
            this(sender, text, user, false);
        }
    }
}
