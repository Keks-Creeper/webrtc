package rtc;

import java.net.InetAddress;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class AdminPanel extends Screen {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private IPList whitelistList;
    private IPList logList;

    public AdminPanel() {
        super(Component.literal("Admin Panel"));
    }

    @Override
    protected void init() {
        super.init();

        int margin = 20;
        int gap = 20;

        int listWidth = (width - margin * 2 - gap) / 2;
        int listHeight = height - 75;
        int listY = 10;

        // Left: Whitelist
        whitelistList = new IPList(margin, listY, listWidth, listHeight);

        // Right: Connection log
        logList = new IPList(
                margin + listWidth + gap,
                listY,
                listWidth,
                listHeight);

        // Populate whitelist
        IPHandler.WHITELIST.keySet().forEach(ip -> whitelistList.addIP(ip, "Whitelisted"));

        // Populate connection log (newest first)
        IPHandler.IPS.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .forEach(entry -> logList.addIP(
                        entry.getKey(),
                        FORMATTER.format(
                                Instant.ofEpochMilli(entry.getValue())),
                        true));

        addRenderableWidget(whitelistList);
        addRenderableWidget(logList);

        addRenderableWidget(
                Button.builder(
                        Component.literal("Done"),
                        button -> onClose()).bounds(width / 2 - 50, height - 27, 100, 20).build());
    }

    @Override
    public void render(
            GuiGraphics graphics,
            int mouseX,
            int mouseY,
            float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);

        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(font, "Whitelist", width / 4, 3, 0x55FF55);
        graphics.drawCenteredString(font, "Connection Log", width * 3 / 4, 3, 0xFFFFFF);
    }

    private class IPList extends AbstractSelectionList<IPList.IPEntry> {

        public IPList(int x, int y, int listWidth, int listHeight) {
            super(
                    Minecraft.getInstance(),
                    listWidth,
                    listHeight,
                    y,
                    36);

            setX(x);
        }

        public void addIP(
                InetAddress ip,
                String detail) {
            addIP(ip, detail, false);
        }

        public void addIP(
                InetAddress ip,
                String detail,
                boolean clickable) {
            addEntry(new IPEntry(ip, detail, clickable));
        }

        @Override
        public int getRowWidth() {
            return width - 20;
        }

        @Override
        protected void updateWidgetNarration(
                NarrationElementOutput output) {
        }

        private class IPEntry extends AbstractSelectionList.Entry<IPEntry> {

            private final InetAddress ip;
            private final String detail;
            private final boolean clickable;

            public IPEntry(
                    InetAddress ip,
                    String detail,
                    boolean clickable) {
                this.ip = ip;
                this.detail = detail;
                this.clickable = clickable;
            }

            @Override
            public void render(
                    GuiGraphics graphics,
                    int index,
                    int top,
                    int left,
                    int entryWidth,
                    int entryHeight,
                    int mouseX,
                    int mouseY,
                    boolean hovering,
                    float partialTick) {
                graphics.drawString(
                        font,
                        ip.getHostAddress(),
                        left + 5,
                        top + 4,
                        0xFFFFFF);

                graphics.drawString(
                        font,
                        detail,
                        left + 5,
                        top + 17,
                        0xAAAAAA);

                if (hovering) {
                    graphics.fill(
                            left,
                            top,
                            left + entryWidth,
                            top + entryHeight,
                            0x22FFFFFF);
                }
            }

            @Override
            public boolean mouseClicked(
                    double mouseX,
                    double mouseY,
                    int button) {
                if (button != 0 || !clickable)
                    return false;

                if (!IPHandler.WHITELIST.containsKey(ip)) {
                    IPHandler.WHITELIST.put(ip, "");

                    whitelistList.addIP(ip, "Whitelisted");
                }

                return true;
            }
        }
    }
}
