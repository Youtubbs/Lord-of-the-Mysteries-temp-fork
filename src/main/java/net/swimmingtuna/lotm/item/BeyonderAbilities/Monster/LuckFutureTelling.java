package net.swimmingtuna.lotm.item.BeyonderAbilities.Monster;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.Minecart;
import net.swimmingtuna.lotm.client.ClientConfigs;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class LuckFutureTelling {

    record ProphecyInfo(String tagKey, String messageTemplate, ResourceLocation location , ChatFormatting color, boolean isTimeBased, boolean hasSpecialFormat) {


        public ProphecyInfo(String tagKey, String messageTemplate, ResourceLocation location, ChatFormatting color, boolean isTimeBased) {
            this(tagKey, messageTemplate, location, color, isTimeBased, false);
        }

        ProphecyInfo(String tagKey, String messageTemplate, ResourceLocation location, ChatFormatting color, boolean isTimeBased, boolean hasSpecialFormat) {
            this.tagKey = tagKey;
            this.messageTemplate = messageTemplate;
            this.location = location;
            this.color = color;
            this.isTimeBased = isTimeBased;
            this.hasSpecialFormat = hasSpecialFormat;
        }

        Component buildMessage(int value, boolean isThirdPerson) {
            String pronoun = isThirdPerson ? "their" : "your";
            String subject = isThirdPerson ? "they" : "you";
            String object = isThirdPerson ? "them" : "you";
            String areVerb = isThirdPerson ? "they're" : "you're";

            String formatted = messageTemplate
                    .replace("{pronoun}", pronoun)
                    .replace("{subject}", subject)
                    .replace("{object}", object)
                    .replace("{are}", areVerb);

            if (isTimeBased) {
                String timeText = value == 1 ? " in one second." : " in " + value + " seconds.";
                return Component.literal(formatted + timeText).withStyle(color);
            } else if (hasSpecialFormat) {
                return Component.literal(formatted + ".").withStyle(color);
            } else {
                String plural = value > 1 ? "s" : "";
                String countText = value > 1 ? value + " " : "";
                return Component.literal(formatted
                                .replace("{count}", countText)
                                .replace("{plural}", plural) + ".")
                        .withStyle(color);
            }
        }
    }

    private static final List<ProphecyInfo> PROPHECY_TYPES = List.of(
            new ProphecyInfo("luckMeteor", "A meteor will drop on {pronoun} head", new ResourceLocation("lotm:/textures/particle/meteor.png"), ChatFormatting.DARK_RED, true),
            new ProphecyInfo("luckLightningLOTM",  "A strengthened lightning bolt will strike {object}", new ResourceLocation("lotm:/textures/particle/lotmlightning.png"), ChatFormatting.RED, true),
            new ProphecyInfo("luckParalysis", "{subject} will be paralyzed temporarily", new ResourceLocation("lotm:/textures/particle/googaze.png"), ChatFormatting.RED, true), //todo add real para
            new ProphecyInfo("luckUnequipArmor", "{subject}'s armor will be unequipped", new ResourceLocation("lotm:/textures/particle/windunequiparmor.png"), ChatFormatting.RED, true),
            new ProphecyInfo("luckWarden", "A warden will spawn at {pronoun} location", new ResourceLocation("lotm:/textures/particle/warden.png"), ChatFormatting.RED, true),
            new ProphecyInfo("luckPoison", "{subject} will be poisoned", new ResourceLocation("lotm:poison"), ChatFormatting.RED, true),
            new ProphecyInfo("luckTornado", "A tornado will spawn at {pronoun} location", new ResourceLocation("lotm:/textures/particle/tornado.png"), ChatFormatting.DARK_RED, true),
            new ProphecyInfo("luckStone", "A stone block will drop on {pronoun} head", new ResourceLocation("lotm:/textures/particle/fallingstone.png"), ChatFormatting.RED, true),
            new ProphecyInfo("luckDiamonds", "Diamonds will appear at {pronoun} feet", new ResourceLocation("lotm:/textures/particle/luckdiamond.png"), ChatFormatting.GREEN, true),

            new ProphecyInfo("luckDoubleDamage", "{subject}'s next {count} attack{plural} will deal double damage", new ResourceLocation("lotm:/textures/particle/doubledamage.png"), ChatFormatting.RED, false),
            new ProphecyInfo("luckIgnoreDamage", "{subject} will ignore {count} next damage instance{plural}", new ResourceLocation("lotm:/textures/particle/ignoredamage.png"), ChatFormatting.GREEN, false),
            new ProphecyInfo("luckHalveDamage", "{subject} will take only half damage for the next {count} hit{plural}", new ResourceLocation("lotm:/textures/particle/halfdamage.png"), ChatFormatting.GREEN, false),
            new ProphecyInfo("luckAttackerPoisoned", "{subject}'s next attacker will be poisoned", new ResourceLocation("lotm:/textures/particle/attackerpoisoned.png"), ChatFormatting.GREEN, false),
            new ProphecyInfo("luckIgnoreMobs", "The next time {are} targeted by a mob, the mob will ignore {object}", new ResourceLocation("lotm:/textures/particle/ignoremobs.png"), ChatFormatting.GREEN, false),
            new ProphecyInfo("windMovingProjectilesCounter", "The next time a projectile heads toward {object}, the wind will deflect it", new ResourceLocation("lotm:/textures/particle/windmovingprojectiles.png"), ChatFormatting.GREEN, false, false),

            new ProphecyInfo("luckLightningMC", "A lightning bolt will strike near {object} the next time {are} at low health", new ResourceLocation("lotm:/textures/particle/mclightning.png"), ChatFormatting.RED, false, true),
            new ProphecyInfo("luckRegeneration", "The next time {are} at low health, {subject} will rapidly regenerate", new ResourceLocation("lotm:/textures/particle/regeneration.png"), ChatFormatting.GREEN, false, true)
    );

    public static List<Object> displayProphecies(@NotNull LivingEntity target, boolean isThirdPerson) {
        CompoundTag tag = target.getPersistentData();
        List<Object> prophecies = new ArrayList<>();

        for (ProphecyInfo prophecy : PROPHECY_TYPES) {
            if (ClientConfigs.SHOW_PROPHECY_AMOUNT.get() > 0 && prophecies.size() >= ClientConfigs.SHOW_PROPHECY_AMOUNT.get()){
                break;
            }
            int value = tag.getInt(prophecy.tagKey());
            if (value >= 1) {
                var manager = Minecraft.getInstance().getResourceManager();
                if (prophecy.location() != null && manager.getResource(prophecy.location()).isPresent()) {
                    prophecies.add(prophecy.location());
                } else {
                    prophecies.add(prophecy.buildMessage(value, isThirdPerson));
                }
            }
        }
        return prophecies;
    }

}
