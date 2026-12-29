package jp.main.taikun.astralsingularity.client;

import jp.main.taikun.astralsingularity.ASPLang;
import jp.main.taikun.astralsingularity.item.SingularityItem;
import jp.main.taikun.astralsingularity.network.ASPNetwork;
import jp.main.taikun.astralsingularity.tile.TileSingularityCompressor;
import jp.main.taikun.astralsingularity.tile.TileSingularityMachine;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.GuiInnerScreen;
import mekanism.client.gui.element.button.TranslationButton;
import mekanism.client.gui.element.text.GuiTextField;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.util.text.InputValidator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** 圧縮機と展開機の画面。中身の個数を段ごとに表示し、目標の段を選ぶ。 */
public class GuiSingularityMachine<TILE extends TileSingularityMachine>
        extends GuiConfigurableTile<TILE, MekanismTileContainer<TILE>> {

    private static final int SCREEN_X = 29;
    private static final int SCREEN_WIDTH = 118;
    private static final int BUTTON_Y = 60;
    private static final int MINUS_X = SCREEN_X + 11;
    private static final int FIELD_X = MINUS_X + 16;

    private GuiTextField targetField;
    /** 入力欄に最後に入れた段。サーバーから違う値が届いたら書き直す。 */
    private int fieldTier = -1;
    private boolean editing;

    public GuiSingularityMachine(MekanismTileContainer<TILE> container, Inventory inv, Component title) {
        super(container, inv, title);
        inventoryLabelY += 2;
        titleLabelY = 5;
        dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new GuiInnerScreen(this, SCREEN_X, 16, SCREEN_WIDTH, 42, this::screenLines).spacing(1).textScale(0.7F));
        addRenderableWidget(new TranslationButton(this, MINUS_X, BUTTON_Y, 14, 12, ASPLang.MINUS,
                () -> sendTarget(tile.getTargetTier() - 1)));
        addRenderableWidget(new TranslationButton(this, SCREEN_X + SCREEN_WIDTH - 14, BUTTON_Y, 14, 12, ASPLang.PLUS,
                () -> sendTarget(tile.getTargetTier() + 1)));
        targetField = addRenderableWidget(new GuiTextField(this, FIELD_X, BUTTON_Y, 75, 12));
        targetField.setScale(0.8F);
        targetField.setMaxLength(10);
        targetField.setInputValidator(InputValidator.DIGIT);
        targetField.setEnterHandler(this::applyField);
        fieldTier = -1;
        if (tile instanceof TileSingularityCompressor compressor) {
            addRenderableWidget(new TranslationButton(this, 149, 38, 22, 14, ASPLang.DUMP,
                    () -> ASPNetwork.sendSetting(tile.getBlockPos(), TileSingularityMachine.SETTING_DUMP, compressor.isDumping() ? 0 : 1)));
        }
    }

    @Override
    public void containerTick() {
        super.containerTick();
        boolean focused = targetField.isTextFieldFocused();
        if (editing && !focused) {
            applyField();
        } else if (!focused && fieldTier != tile.getTargetTier()) {
            showInField(tile.getTargetTier());
        }
        editing = focused;
    }

    private void showInField(int tier) {
        fieldTier = tier;
        targetField.setText(Integer.toString(tier));
    }

    /** 範囲の外の数字は、いちばん近い段に直す。 */
    private void applyField() {
        String text = targetField.getText();
        if (text.isEmpty()) {
            showInField(tile.getTargetTier());
            return;
        }
        int tier = (int) Math.max(tile.minTarget(), Math.min(tile.maxTarget(), Long.parseLong(text)));
        showInField(tier);
        // 入力欄を反映したあとは、サーバーから届く値を待つ間に古い値へ戻さない。
        tile.previewTargetTier(tier);
        sendTarget(tier);
    }

    private void sendTarget(int tier) {
        if (tier >= tile.minTarget() && tier <= tile.maxTarget()) {
            ASPNetwork.sendSetting(tile.getBlockPos(), TileSingularityMachine.SETTING_TARGET, tier);
        }
    }

    private List<Component> screenLines() {
        if (tile.getShownItem().isEmpty()) {
            return List.of(ASPLang.EMPTY.translate());
        }
        List<Component> lines = new ArrayList<>();
        Component name = tile.getShownItem().getHoverName();
        lines.add(tile instanceof TileSingularityCompressor compressor && compressor.isDumping()
                ? ASPLang.DUMPING.translate(name) : name);
        for (int row = 0; row < TileSingularityMachine.SHOWN_TIERS; row++) {
            if (tile.getShownCount(row) > 0) {
                lines.add(ASPLang.TIER_COUNT.translate(tierName(tile.getShownTier(row)), String.format("%,d", tile.getShownCount(row))));
            }
        }
        return lines;
    }

    private static Component tierName(int tier) {
        return tier == 0 ? ASPLang.TIER_ITEM.translate() : Component.literal(SingularityItem.tierName(tier));
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        renderTitleText(graphics);
        drawString(graphics, playerInventoryTitle, inventoryLabelX, inventoryLabelY, titleTextColor());
        drawScaledCenteredText(graphics, tile.getTargetTier() == 0 ? ASPLang.TIER_ITEM.translate() : ASPLang.TARGET.translate(),
                MINUS_X / 2F + 3, BUTTON_Y + 3, titleTextColor(), 0.8F);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }
}
