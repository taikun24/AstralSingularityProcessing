package jp.main.taikun.astralsingularity.shots;

import com.mojang.blaze3d.platform.NativeImage;
import jp.main.taikun.astralsingularity.AstralSingularity;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.registry.ASPBlocks;
import jp.main.taikun.astralsingularity.registry.ASPItems;
import jp.main.taikun.astralsingularity.tile.TileSingularityMachine;
import jp.main.taikun.astralsingularity.upgrade.ProcessingUpgrade;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** 見た目の確認用。平らなワールドを作って画面を順に開き、撮影して終了する。{@code clientShots} の起動設定でだけ動く。 */
@Mod.EventBusSubscriber(modid = AstralSingularity.MOD_ID, value = Dist.CLIENT)
public final class ClientShots {

    private static final boolean ENABLED = Boolean.getBoolean("asp.shots");
    private static final int SETTLE_TICKS = 15;

    private record Shot(String name, Runnable setup) {
    }

    private static final List<Shot> SHOTS = new ArrayList<>();
    private static boolean started;
    private static int index = -1;
    private static int wait = 60;

    private ClientShots() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!started) {
            if (mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                started = true;
                createWorld(mc);
            }
            return;
        }
        parkMouse(mc);
        if (mc.player == null || mc.getSingleplayerServer() == null || wait-- > 0) {
            return;
        }
        if (index < 0) {
            addShots(mc);
        } else {
            save(mc, SHOTS.get(index).name);
        }
        if (++index >= SHOTS.size()) {
            AstralSingularity.LOGGER.info("ClientShots finished: {}", SHOTS.size());
            mc.stop();
            return;
        }
        SHOTS.get(index).setup.run();
        wait = SETTLE_TICKS;
    }

    /** 実際のカーソルは動かさず、ゲームが覚えている位置だけを隅へ移す。 */
    private static void parkMouse(Minecraft mc) {
        ObfuscationReflectionHelper.setPrivateValue(MouseHandler.class, mc.mouseHandler, 0D, "f_91507_");
        ObfuscationReflectionHelper.setPrivateValue(MouseHandler.class, mc.mouseHandler, 0D, "f_91508_");
    }

    private static void createWorld(Minecraft mc) {
        LevelSettings settings = new LevelSettings("shots", GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                new GameRules(), WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel("shots", settings, new WorldOptions(0, false, false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
    }

    private static void save(Minecraft mc, String name) {
        File file = new File(mc.gameDirectory, "shots/" + name + ".png");
        file.getParentFile().mkdirs();
        try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(file);
        } catch (java.io.IOException e) {
            AstralSingularity.LOGGER.error("Cannot save {}", file, e);
        }
    }

    private static void onServer(Minecraft mc, BiConsumer<ServerLevel, ServerPlayer> action) {
        mc.getSingleplayerServer().execute(() -> {
            ServerPlayer player = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
            action.accept(player.serverLevel(), player);
        });
    }

    private static void addShots(Minecraft mc) {
        BlockPos origin = mc.player.blockPosition();
        BlockPos compressor = origin.offset(-1, 0, 3);
        BlockPos expander = origin.offset(1, 0, 3);
        BlockPos crusher = origin.offset(3, 0, 3);
        SHOTS.add(new Shot("world", () -> onServer(mc, (level, player) -> {
            level.setDayTime(6000);
            fill(place(level, compressor, ASPBlocks.SINGULARITY_COMPRESSOR.getBlock()), 2, Items.RAW_IRON, 1_234_567_890, 65);
            fill(place(level, expander, ASPBlocks.SINGULARITY_EXPANDER.getBlock()), 0, Items.OAK_LOG, 2_000_000_000, 0);
            place(level, crusher, MekanismBlocks.CRUSHER.getBlock()).getComponent().addUpgrades(ProcessingUpgrade.get(), 1);
            level.setBlockAndUpdate(origin.offset(0, 1, 5), Blocks.BLACK_CONCRETE.defaultBlockState());
            ItemFrame frame = new ItemFrame(level, origin.offset(0, 1, 4), Direction.NORTH);
            frame.setItem(SingularityApi.create(Items.DIAMOND, 1, 1));
            level.addFreshEntity(frame);
            player.teleportTo(level, origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, 0, 25);
            Item[] contents = {Items.RAW_IRON, Items.OAK_LOG, Items.DIAMOND, Items.COBBLESTONE, Items.WHEAT_SEEDS};
            for (int tier = 1; tier <= 3; tier++) {
                for (int i = 0; i < contents.length; i++) {
                    player.getInventory().setItem(tier * 9 + i, SingularityApi.create(contents[i], tier, 1 + i * 15));
                }
            }
            player.getInventory().setItem(0, SingularityApi.create(Items.RAW_IRON, 2, 1));
            player.getInventory().setItem(1, new ItemStack(ASPItems.PROCESSING_UPGRADE.get(), 3));
            player.getInventory().setItem(2, ASPBlocks.SINGULARITY_COMPRESSOR.getItemStack());
            player.getInventory().setItem(3, ASPBlocks.SINGULARITY_EXPANDER.getItemStack());
            player.getInventory().setItem(4, new ItemStack(ASPItems.SINGULARITY.get()));
            Item cellItem = ForgeRegistries.ITEMS.getValue(AstralSingularity.rl("singularity_cell"));
            player.getInventory().setItem(5, new ItemStack(cellItem));
            player.drop(SingularityApi.create(Items.COBBLESTONE, 1, 1), false);
        })));
        SHOTS.add(new Shot("active", () -> onServer(mc, (level, player) -> {
            // 空の展開機などは次の tick で停止中に戻るので、撮影の間だけ見た目を直接変える。
            for (BlockPos pos : List.of(compressor, expander)) {
                mc.execute(() -> mc.level.setBlock(pos, Attribute.setActive(mc.level.getBlockState(pos), true), 2));
            }
        })));
        for (int i = 1; i <= 3; i++) {
            SHOTS.add(new Shot("stars_" + i, () -> mc.setScreen(new StarScreen())));
        }
        SHOTS.add(new Shot("compressor", () -> open(mc, compressor)));
        SHOTS.add(new Shot("compressor_dumping", () -> onServer(mc, (level, player) ->
                ((TileSingularityMachine) level.getBlockEntity(compressor)).handleSetting(TileSingularityMachine.SETTING_DUMP, 1))));
        SHOTS.add(new Shot("expander", () -> open(mc, expander)));
        SHOTS.add(new Shot("expander_highest", () -> onServer(mc, (level, player) -> {
            TileSingularityMachine tile = (TileSingularityMachine) level.getBlockEntity(expander);
            tile.getStorage().read(new CompoundTag());
            tile.getStorage().load(Items.RAW_IRON, Integer.MAX_VALUE);
            tile.handleSetting(TileSingularityMachine.SETTING_TARGET, Integer.MAX_VALUE - 1);
            player.getInventory().setItem(0, SingularityApi.create(Items.RAW_IRON, 11, 1));
            player.getInventory().setItem(6, SingularityApi.create(Items.RAW_IRON, Integer.MAX_VALUE, 1));
        })));
        SHOTS.add(new Shot("crusher", () -> open(mc, crusher)));
        SHOTS.add(new Shot("inventory", () -> {
            onServer(mc, (level, player) -> player.setGameMode(GameType.SURVIVAL));
            mc.player.closeContainer();
            mc.setScreen(new InventoryScreen(mc.player));
        }));
    }

    private static TileEntityMekanism place(ServerLevel level, BlockPos pos, Block block) {
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        return (TileEntityMekanism) level.getBlockEntity(pos);
    }

    private static void fill(TileEntityMekanism tile, int target, Item item, int items, int singularities) {
        TileSingularityMachine machine = (TileSingularityMachine) tile;
        machine.handleSetting(TileSingularityMachine.SETTING_TARGET, target);
        machine.getStorage().insert(item, 0, items, 2, false);
        machine.getStorage().insert(item, 1, singularities, 2, false);
    }

    private static void open(Minecraft mc, BlockPos pos) {
        onServer(mc, (level, player) -> ((TileEntityMekanism) level.getBlockEntity(pos)).openGui(player));
    }

    /** 圧縮シンギュラリティを大きく並べる。上の段は中身なし、下の段は中身あり。 */
    private static final class StarScreen extends Screen {

        private StarScreen() {
            super(Component.empty());
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(0, 0, width, height, 0xFF20202A);
            graphics.fill(width / 2, 0, width, height, 0xFF8B8B8B);
            graphics.pose().pushPose();
            graphics.pose().scale(5, 5, 5);
            graphics.renderItem(new ItemStack(ASPItems.SINGULARITY.get()), 3, 3);
            for (int tier = 1; tier <= 3; tier++) {
                graphics.renderItem(SingularityApi.create(Items.RAW_IRON, tier, 1), 3 + tier * 20, 3);
                graphics.renderItem(SingularityApi.create(Items.DIAMOND_BLOCK, tier, 1), 3 + tier * 20, 26);
            }
            graphics.pose().popPose();
            Item cell = ForgeRegistries.ITEMS.getValue(AstralSingularity.rl("singularity_cell"));
            ItemStack filled = new ItemStack(cell);
            try {
                filled.setTag(TagParser.parseTag("{contents:[{id:\"minecraft:raw_iron\",tiers:{starts:[L;0L,1L,2L],values:[I;1410065408,4,0]}},"
                        + "{id:\"minecraft:diamond\",tiers:{starts:[L;0L,1L],values:[I;5,0]}}]}"));
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                throw new IllegalStateException(e);
            }
            graphics.renderTooltip(font, filled, 20, height - 40);
        }
    }
}
