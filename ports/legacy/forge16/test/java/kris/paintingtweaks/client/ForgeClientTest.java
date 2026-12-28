package kris.paintingtweaks.client;

import kris.paintingtweaks.ActionPacket;
import kris.paintingtweaks.MotiveAccess;
import kris.paintingtweaks.PaintingItems;
import kris.paintingtweaks.PaintingTweaks;
import kris.paintingtweaks.config.PaintingTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraftforge.fml.client.gui.screen.ModListScreen;
import net.minecraftforge.fml.client.gui.widget.ModListWidget;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.Motive;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod("krispaintingtweaks_test")
public final class ForgeClientTest {
    static final ResourceLocation CASTLE = new ResourceLocation("krispaintingtweaks_test", "castle");
    private static int permissionTicks;

    public ForgeClientTest() {
        if (FMLEnvironment.dist == Dist.CLIENT && Boolean.getBoolean("krispaintingtweaks.clientTest")) {
            FMLJavaModLoadingContext.get().getModEventBus().addGenericListener(Motive.class, ForgeClientTest::registerCastle);
            MinecraftForge.EVENT_BUS.addListener(new VintageClientTest()::afterTick);
        }
    }

    private static void registerCastle(RegistryEvent.Register<Motive> event) {
        event.getRegistry().register(new Motive(80, 32).setRegistryName(CASTLE));
    }

    static void verifyCastle(Minecraft client) {
        var design = MotiveAccess.find(CASTLE).orElseThrow(() -> new AssertionError("Missing Forge painting"));
        var wall = client.player.blockPosition().above(12).south();
        var sizes = new PreviewSizes();
        for (int y = 0; y < 2; y++) {
            for (int x = -2; x <= 2; x++) {
                client.level.setBlockAndUpdate(wall.offset(x, y, 0), Blocks.STONE.defaultBlockState());
            }
        }
        var choices = sizes.prepare(Registry.MOTIVE, client.level, wall, Direction.NORTH);
        if (!choices.contains(design) || !sizes.canFit(design.value())) throw new AssertionError("Missing 5x2 preview");
        var painting = new Painting(client.level, wall.north(), Direction.NORTH);
        if (painting.motive != design.value() || !painting.survives()) throw new AssertionError("5x2 painting placement");
        var item = PaintingItems.preserved(painting);
        if (!PaintingItems.explicit(item) || !CASTLE.toString().equals(PaintingItems.tag(item).getString("Motive"))) {
            throw new AssertionError("Lost Forge painting namespace");
        }
        var art = ArtMetadata.from(item);
        if (art == null || !CASTLE.equals(art.id()) || !CASTLE.equals(art.asset()) || art.width() != 5 || art.height() != 2) {
            throw new AssertionError("Wrong 5x2 painting metadata");
        }
        client.level.setBlockAndUpdate(wall.offset(2, 1, 0), Blocks.AIR.defaultBlockState());
        sizes.prepare(Registry.MOTIVE, client.level, wall, Direction.NORTH);
        if (sizes.canFit(design.value()) || painting.survives()) throw new AssertionError("Unsupported 5x2 painting");
    }

    // A successful round trip has to reach both packet handlers and the active player.
    static boolean permissionsReady(Minecraft client) {
        if (++permissionTicks > 120) throw new AssertionError("No Forge painting permissions reply");
        if (permissionTicks == 1) {
            PaintingTweaksConfig.get().brushCycling = true;
            if (!ActionClient.available()) throw new AssertionError("Forge channel unavailable");
            ActionClient.send(new ActionPacket(ActionPacket.QUERY));
            return false;
        }
        var player = client.player;
        var original = player.getMainHandItem();
        try {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FEATHER));
            return TweakKeys.brushEnabled(player);
        } finally {
            player.setItemInHand(InteractionHand.MAIN_HAND, original);
        }
    }

    // Selecting the entry loads Forge's logo and details even without Cloth Config.
    // Opening the settings factory directly skips this step.
    static boolean selectMod(Minecraft client) {
        var mods = new ModListScreen(client.screen);
        client.setScreen(mods);
        for (var child : mods.children()) {
            if (!(child instanceof ModListWidget list)) continue;
            for (var entry : list.children()) {
                if (!PaintingTweaks.MOD_ID.equals(entry.getInfo().getModId())) continue;
                entry.mouseClicked(0, 0, 0);
                if (list.getSelected() != entry) throw new AssertionError("Forge mod selection failed");
                boolean cloth = ModList.get().isLoaded("cloth-config");
                if (cloth != configButton(mods).active) throw new AssertionError("Unexpected Config button state");
                if (Boolean.getBoolean("kpt.requireMenu") && !cloth) throw new AssertionError("Cloth Config missing");
                if (Boolean.getBoolean("kpt.noMenu") && cloth) throw new AssertionError("Unexpected Cloth Config");
                System.out.println("Selected Kris's painting tweaks in the Forge mod list");
                return cloth;
            }
        }
        throw new AssertionError("Painting mod not listed");
    }

    private static Button configButton(Screen screen) {
        for (var child : screen.children()) {
            if (child instanceof Button button && button.getMessage() instanceof TranslatableComponent text
                    && "fml.menu.mods.config".equals(text.getKey())) return button;
        }
        throw new AssertionError("Forge Config button missing");
    }

    static Screen settings(Minecraft client) {
        var button = configButton(client.screen);
        button.mouseClicked(button.x + 2, button.y + 2, 0);
        return client.screen != null && client.screen.getClass().getName().contains("clothconfig")
                ? client.screen : null;
    }
}
