package com.heavenhell.item;

import com.heavenhell.HeavenHellMod;
import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.classes.Subclass;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.registry.ModItems;
import com.heavenhell.skill.Skill;
import com.heavenhell.skill.SkillManager;
import com.heavenhell.skill.Skills;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Un grimorio guarda una sola habilidad: dice cuál es, de qué rango y quién puede leerla. */
public class SkillGrimoireItem extends Item {

    private static final String TAG = "Skill";

    /** Las tapas, en el orden de los modelos (ver tools/grimorios.py). */
    public static final String[] SCHOOLS = {"arcane", "fire", "ice", "wind", "water", "lightning", "shadow", "blood",
            "soul", "holy", "barrier", "steel", "aura"};

    public SkillGrimoireItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(Skill skill) {
        ItemStack stack = new ItemStack(ModItems.SKILL_GRIMOIRE.get());
        stack.getOrCreateTag().putString(TAG, skill.getId());
        return stack;
    }

    @Nullable
    public static Skill skillOf(ItemStack stack) {
        return stack.getTag() == null ? null : Skills.get(stack.getTag().getString(TAG));
    }

    public static String school(Skill skill) {
        Subclass spec = skill.getSubclass();
        if (spec != Subclass.NONE) {
            return switch (spec) {
                case PYROMANCER, FLAME_KNIGHT -> "fire";
                case CRYOMANCER, FROST_KNIGHT -> "ice";
                case AEROMANCER, GALE_KNIGHT -> "wind";
                case HYDROMANCER -> "water";
                case ELECTROMANCER, STORM_KNIGHT -> "lightning";
                default -> "aura";
            };
        }
        return switch (skill.getSystemClass()) {
            case MAGE -> "arcane";
            case SHADOW_MONARCH, DARK_KNIGHT, DARK_MAGE -> "shadow";
            case VAMPIRE -> "blood";
            case SOUL_DEVOURER -> "soul";
            case EXORCIST, DIVINE_KNIGHT, DIVINE_MAGE, SAINT, VALKYRIE -> "holy";
            case BARRIER_MASTER -> "barrier";
            case NONE -> "aura";
            default -> "steel";
        };
    }

    /** Índice de la tapa, para el modelo del ítem. */
    public static int schoolIndex(ItemStack stack) {
        Skill skill = skillOf(stack);
        if (skill != null) {
            String school = school(skill);
            for (int i = 0; i < SCHOOLS.length; i++) {
                if (SCHOOLS[i].equals(school)) {
                    return i;
                }
            }
        }
        return 0;
    }

    @Override
    public Component getName(ItemStack stack) {
        Skill skill = skillOf(stack);
        if (skill == null) {
            return super.getName(stack);
        }
        return Component.translatable("item." + HeavenHellMod.MODID + ".skill_grimoire." + school(skill), skill.getName());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        Skill skill = skillOf(stack);
        if (skill == null) {
            return;
        }
        String key = "item." + HeavenHellMod.MODID + ".skill_grimoire.";
        String rank = skill.getRank();
        ChatFormatting color = switch (rank) {
            case "S" -> ChatFormatting.GOLD;
            case "A" -> ChatFormatting.LIGHT_PURPLE;
            case "B" -> ChatFormatting.AQUA;
            case "C" -> ChatFormatting.GREEN;
            default -> ChatFormatting.GRAY;
        };
        tooltip.add(Component.translatable(key + "rank", rank).withStyle(color));
        Component who = skill.getSubclass() != Subclass.NONE ? skill.getSubclass().getDisplayName()
                : skill.getSystemClass() != SystemClass.NONE ? skill.getSystemClass().getDisplayName()
                : Component.translatable(key + "anyone");
        tooltip.add(Component.translatable(key + "for", who, skill.getUnlockLevel()).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(skill.getDescription().copy().withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Skill skill = skillOf(stack);
        if (!(player instanceof ServerPlayer server) || skill == null) {
            return InteractionResultHolder.success(stack);
        }
        PlayerSystemData data = ModCapabilities.get(server);
        boolean mine = skill.getSystemClass() == SystemClass.NONE ? data.getSystemClass() != SystemClass.NONE
                : skill.getSystemClass() == data.getSystemClass()
                && (skill.getSubclass() == Subclass.NONE || skill.getSubclass() == data.getSubclass())
                && !(skill.isBaseOnly() && data.getSubclass() != Subclass.NONE);
        if (!mine) {
            return refuse(server, stack, Component.translatable("message.heavenhell.tome_wrong"));
        }
        if (data.getLearned().contains(skill.getId()) || skill.availableFor(data)) {
            return refuse(server, stack, Component.translatable("message.heavenhell.tome_nothing"));
        }
        if (data.getLevel() < skill.getUnlockLevel()) {
            return refuse(server, stack, Component.translatable("message.heavenhell.tome_level", skill.getUnlockLevel()));
        }
        java.util.Set<String> before = SkillManager.available(data);
        data.getLearned().add(skill.getId());
        SkillManager.announceNew(server, before);
        AwakeningManager.sync(server);
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.8F);
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        return InteractionResultHolder.consume(stack);
    }

    private static InteractionResultHolder<ItemStack> refuse(ServerPlayer player, ItemStack stack, Component why) {
        player.displayClientMessage(why, true);
        return InteractionResultHolder.fail(stack);
    }
}
