package net.swimmingtuna.lotm.init;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.network.IContainerFactory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.swimmingtuna.lotm.LOTM;
import net.swimmingtuna.lotm.blocks.stations.condensation_chamber.gui.CondensationChamberMenu;
import net.swimmingtuna.lotm.blocks.stations.potion_cauldron.gui.PotionCauldronMenu;
import net.swimmingtuna.lotm.screen.ConcealedBundleMenu;

public class MenuInit {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, LOTM.MOD_ID);

    public static final RegistryObject<MenuType<PotionCauldronMenu>> POTION_CAULDRON_MENU =
            registerMenuType("potion_cauldron_menu", PotionCauldronMenu::new);
    public static final RegistryObject<MenuType<ConcealedBundleMenu>> CONCEALED_BUNDLE_MENU =
            registerMenuType("concealed_bundle_menu", ConcealedBundleMenu::new);
    public static final RegistryObject<MenuType<CondensationChamberMenu>> CONDENSATION_CHAMBER_MENU =
            registerMenuType("condensation_chamber_menu", CondensationChamberMenu::new);

    private static <T extends AbstractContainerMenu> RegistryObject<MenuType<T>> registerMenuType(String name, IContainerFactory<T> factory) {
        return MENUS.register(name, () -> IForgeMenuType.create(factory));
    }

    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
    }
}
