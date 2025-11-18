package net.swimmingtuna.lotm.client.suggest;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import net.swimmingtuna.lotm.networking.LOTMNetworkHandler;
import net.swimmingtuna.lotm.networking.packet.SuggestionRequestC2S;
import net.swimmingtuna.lotm.networking.packet.SuggestionResponseS2C;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Client suggestions GUI that shows typed entries returned from the server and
 * falls back to local registry enumeration when necessary.
 */
public class SuggestionScreen extends Screen {
    private static final Component TITLE = Component.literal("Divination Suggestions");
    private static final String[] TYPE_SEQUENCE = {"all", "block", "entity", "biome", "structure", "poi", "player"};
    private static final long SERVER_REQUEST_COOLDOWN_MS = 200L;
    private static final int ENTRY_HEIGHT = 24;
    private static final int LIST_TOP_Y = 40;

    private final Minecraft mc;
    private final List<SuggestionEntry> entries = new ArrayList<>();
    private final List<EntryWidget> entryWidgets = new ArrayList<>();

    private EditBox filterBox;
    private Button typeButton;
    private int scrollOffset;
    private String typeFilter = "all";
    private String lastServerPrefix = "";
    private String lastServerType = "all";
    private long lastServerRequestMs;

    public SuggestionScreen() {
        super(TITLE);
        this.mc = Minecraft.getInstance();
    }

    @Override
    protected void init() {
        super.init();

        entries.clear();
        entryWidgets.clear();
        scrollOffset = 0;

        int typeButtonWidth = 100;
        int filterRightPadding = 20 + typeButtonWidth;

        filterBox = new EditBox(this.font, 10, 12, Math.max(80, this.width - filterRightPadding - 10), 18, Component.literal("Filter"));
        filterBox.setMaxLength(128);
        filterBox.setResponder(this::onFilterChanged);
        filterBox.setBordered(true);
        filterBox.setValue("");
        this.addRenderableWidget(filterBox);
        this.setInitialFocus(filterBox);

        typeButton = Button.builder(typeLabel(), btn -> cycleType())
                .bounds(this.width - typeButtonWidth - 10, 10, typeButtonWidth, 20)
                .build();
        this.addRenderableWidget(typeButton);

        requestServerSuggestions(filterBox.getValue());
        rebuildList();
    }

    private void cycleType() {
        int idx = 0;
        for (int i = 0; i < TYPE_SEQUENCE.length; i++) {
            if (TYPE_SEQUENCE[i].equals(this.typeFilter)) {
                idx = i;
                break;
            }
        }
        this.typeFilter = TYPE_SEQUENCE[(idx + 1) % TYPE_SEQUENCE.length];
        updateTypeButtonLabel();
        this.scrollOffset = 0;
        requestServerSuggestions(filterBox != null ? filterBox.getValue() : "");
        rebuildList();
    }

    private void updateTypeButtonLabel() {
        if (typeButton != null) typeButton.setMessage(typeLabel());
    }

    private Component typeLabel() {
        String display;
        if ("poi".equals(this.typeFilter)) display = "POI";
        else display = toTitleCase(this.typeFilter);
        return Component.literal("Type: " + display);
    }

    private void rebuildList() {
        entries.clear();
        entryWidgets.forEach(this::removeWidget);
        entryWidgets.clear();

        String prefix = filterBox != null ? filterBox.getValue().toLowerCase(Locale.ROOT) : "";

        try {
            List<SuggestionResponseS2C.Entry> serverList = SuggestionClient.getSuggestions();
            if (!serverList.isEmpty()) {
                for (SuggestionResponseS2C.Entry entry : serverList) {
                    addEntryFromId(entry.id(), entry.type(), prefix);
                }
            } else {
                populateFallback(prefix);
            }
        } catch (Exception ignored) {
            // Prefer failing silently over crashing the GUI.
        }

        entries.sort(Comparator.comparing(e -> e.displayName().getString(), String.CASE_INSENSITIVE_ORDER));

        int visibleRows = getVisibleRows();
        int maxScroll = Math.max(0, entries.size() - visibleRows);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));

        int startY = LIST_TOP_Y;
        for (int i = 0; i < visibleRows && (i + scrollOffset) < entries.size(); i++) {
            SuggestionEntry entry = entries.get(i + scrollOffset);
            EntryWidget widget = new EntryWidget(10, startY + i * ENTRY_HEIGHT, this.width - 20, ENTRY_HEIGHT - 2, entry);
            entryWidgets.add(addRenderableWidget(widget));
        }
    }

    private void populateFallback(String prefix) {
        int limit = 0;

        if (matchesTypeFilter("block")) {
            for (ResourceLocation rl : ForgeRegistries.BLOCKS.getKeys()) {
                if (limit >= 60) break;
                if (addEntryFromId(rl.toString(), "block", prefix)) limit++;
            }
        }

        if (limit < 120 && matchesTypeFilter("entity")) {
            for (ResourceLocation rl : ForgeRegistries.ENTITY_TYPES.getKeys()) {
                if (limit >= 120) break;
                if (addEntryFromId(rl.toString(), "entity", prefix)) limit++;
            }
        }

        if (mc.level != null) {
            if (limit < 200 && matchesTypeFilter("biome")) {
                Registry<Biome> biomeReg = mc.level.registryAccess().registryOrThrow(Registries.BIOME);
                for (var entry : biomeReg.entrySet()) {
                    if (limit >= 200) break;
                    ResourceKey<Biome> key = entry.getKey();
                    ResourceLocation loc = key.location();
                    if (addEntryFromId(loc.toString(), "biome", prefix)) limit++;
                }
            }

            if (limit < 260 && matchesTypeFilter("structure")) {
                Registry<Structure> structureRegistry = mc.level.registryAccess().registryOrThrow(Registries.STRUCTURE);
                for (var entry : structureRegistry.entrySet()) {
                    if (limit >= 260) break;
                    ResourceKey<Structure> key = entry.getKey();
                    ResourceLocation loc = key.location();
                    if (addEntryFromId(loc.toString(), "structure", prefix)) limit++;
                }
            }

            if (limit < 320 && matchesTypeFilter("poi")) {
                Registry<net.minecraft.world.entity.ai.village.poi.PoiType> poiReg = mc.level.registryAccess().registryOrThrow(Registries.POINT_OF_INTEREST_TYPE);
                for (var entry : poiReg.entrySet()) {
                    if (limit >= 320) break;
                    ResourceKey<net.minecraft.world.entity.ai.village.poi.PoiType> key = entry.getKey();
                    ResourceLocation loc = key.location();
                    if (addEntryFromId(loc.toString(), "poi", prefix)) limit++;
                }
            }
        }

        if (limit < 380 && matchesTypeFilter("player")) {
            if (mc.getSingleplayerServer() != null) {
                var players = mc.getSingleplayerServer().getPlayerList().getPlayers();
                for (var p : players) {
                    if (limit >= 380) break;
                    String name = p.getGameProfile().getName();
                    if (addEntryFromId(name, "player", prefix)) limit++;
                }
            }
        }
    }

    private boolean addEntryFromId(String id, String type, String prefix) {
        if (!matchesTypeFilter(type)) return false;
        if (entries.stream().anyMatch(e -> e.id().equals(id))) return false;

        SuggestionEntry entry = buildEntry(id, type);
        if (entry == null) return false;
        if (!matchesEntryPrefix(entry, prefix)) return false;
        entries.add(entry);
        return true;
    }

    private SuggestionEntry buildEntry(String id, String type) {
        if ("player".equals(type)) {
            Component display = Component.literal(id);
            Component source = Component.literal("Player");
            return new SuggestionEntry(id, type, display, source, ItemStack.EMPTY, (id).toLowerCase(Locale.ROOT));
        }

        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return null;

        Component display = resolveDisplayName(type, rl);
        if (display == null) display = Component.literal(toTitleCase(rl.getPath()));
        Component source = getModDisplayName(rl.getNamespace());
        ItemStack icon = resolveIcon(type, rl);
        String searchable = (display.getString() + " " + id + " " + source.getString()).toLowerCase(Locale.ROOT);
        return new SuggestionEntry(id, type, display, source, icon, searchable);
    }

    private Component resolveDisplayName(String type, ResourceLocation rl) {
        return switch (type) {
            case "block" -> {
                var block = ForgeRegistries.BLOCKS.getValue(rl);
                yield block != null ? block.getName() : null;
            }
            case "entity" -> {
                EntityType<?> entityType = ForgeRegistries.ENTITY_TYPES.getValue(rl);
                yield entityType != null ? entityType.getDescription() : null;
            }
            case "biome" -> Component.translatable("biome." + rl.getNamespace() + "." + rl.getPath());
            case "structure" -> Component.literal(toTitleCase(rl.getPath()));
            case "poi" -> Component.literal(toTitleCase(rl.getPath()));
            default -> null;
        };
    }

    private ItemStack resolveIcon(String type, ResourceLocation rl) {
        if ("block".equals(type)) {
            var block = ForgeRegistries.BLOCKS.getValue(rl);
            if (block != null) {
                Item item = block.asItem();
                return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
            }
        } else if ("entity".equals(type)) {
            EntityType<?> entityType = ForgeRegistries.ENTITY_TYPES.getValue(rl);
            SpawnEggItem egg = entityType == null ? null : SpawnEggItem.byId(entityType);
            if (egg != null) return new ItemStack(egg);
        }
        return ItemStack.EMPTY;
    }

    private Component getModDisplayName(String namespace) {
        return ModList.get().getModContainerById(namespace)
                .map(container -> Component.literal(container.getModInfo().getDisplayName()))
                .orElseGet(() -> Component.literal(toTitleCase(namespace)));
    }

    private boolean matchesTypeFilter(String candidateType) {
        return "all".equals(this.typeFilter) || Objects.equals(this.typeFilter, candidateType);
    }

    private boolean matchesEntryPrefix(SuggestionEntry entry, String prefix) {
        if (prefix == null || prefix.isEmpty()) return true;
        return entry.searchKey().contains(prefix);
    }

    private int getVisibleRows() {
        return Math.max(1, (this.height - LIST_TOP_Y - 30) / ENTRY_HEIGHT);
    }

    private void onFilterChanged(String newValue) {
        String safe = newValue == null ? "" : newValue;
        scrollOffset = 0;
        requestServerSuggestions(safe);
        rebuildList();
    }

    private void requestServerSuggestions(String prefixRaw) {
        String safePrefix = prefixRaw == null ? "" : prefixRaw;
        long now = System.currentTimeMillis();
        if (safePrefix.equals(lastServerPrefix) && typeFilter.equals(lastServerType) && lastServerRequestMs != 0L) return;
        if (now - lastServerRequestMs < SERVER_REQUEST_COOLDOWN_MS) return;
        LOTMNetworkHandler.sendToServer(new SuggestionRequestC2S(safePrefix, typeFilter));
        lastServerPrefix = safePrefix;
        lastServerType = typeFilter;
        lastServerRequestMs = now;
    }

    /** Called by the client suggestion cache when the server sends an updated list. */
    public void rebuildFromServer() {
        this.scrollOffset = 0;
        this.rebuildList();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int visibleRows = getVisibleRows();
        int maxScroll = Math.max(0, entries.size() - visibleRows);
        if (delta > 0) scrollOffset = Math.max(0, scrollOffset - 1);
        else if (delta < 0) scrollOffset = Math.min(maxScroll, scrollOffset + 1);
        rebuildList();
        return true;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        if (filterBox != null) filterBox.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (filterBox != null && filterBox.keyPressed(keyCode, scanCode, modifiers)) return true;
        if (keyCode == 257 || keyCode == 335) { // Enter key
            rebuildList();
            return true;
        }
        if (keyCode == 256) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (filterBox != null && filterBox.charTyped(codePoint, modifiers)) return true;
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void tick() {
        super.tick();
        if (filterBox != null) filterBox.tick();
    }

    @Override
    public void onClose() {
        mc.setScreen(null);
    }

    private String toTitleCase(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        String[] parts = raw.replace('/', ' ').replace('-', ' ').split("_");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (builder.length() > 0) builder.append(' ');
            builder.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) builder.append(part.substring(1).toLowerCase(Locale.ROOT));
        }
        return builder.length() == 0 ? raw : builder.toString();
    }

    private record SuggestionEntry(String id, String type, Component displayName, Component sourceName, ItemStack icon, String searchKey) {}

    private class EntryWidget extends AbstractWidget {
        private final SuggestionEntry entry;

        EntryWidget(int x, int y, int width, int height, SuggestionEntry entry) {
            super(x, y, width, height, entry.displayName());
            this.entry = entry;
        }

        @Override
        protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            int background = this.isHoveredOrFocused() ? 0x90606060 : 0x60303030;
            guiGraphics.fill(getX(), getY(), getX() + this.width, getY() + this.height, background);

            int textX = getX() + 6;
            if (!entry.icon().isEmpty()) {
                guiGraphics.renderItem(entry.icon(), getX() + 4, getY() + 4, 0);
                textX = getX() + 26;
            }

            guiGraphics.drawString(SuggestionScreen.this.font, entry.displayName(), textX, getY() + 6, 0xFFFFFF, false);
            if (!entry.sourceName().getString().isEmpty()) {
                guiGraphics.drawString(SuggestionScreen.this.font, entry.sourceName(), textX, getY() + 6 + SuggestionScreen.this.font.lineHeight, 0xAAAAAA, false);
            }
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            SuggestionScreen.this.minecraft.setScreen(new ChatScreen("/divinate " + entry.id()));
        }

        @Override
        public void playDownSound(SoundManager soundManager) {
            soundManager.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
            narrationElementOutput.add(NarratedElementType.TITLE, entry.displayName());
            if (!entry.sourceName().getString().isEmpty()) {
                narrationElementOutput.add(NarratedElementType.HINT, entry.sourceName());
            }
        }
    }
}
