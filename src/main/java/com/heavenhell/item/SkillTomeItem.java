package com.heavenhell.item;

import com.heavenhell.awakening.AwakeningManager;
import com.heavenhell.classes.SystemClass;
import com.heavenhell.data.ModCapabilities;
import com.heavenhell.data.PlayerSystemData;
import com.heavenhell.registry.ModItems;
import com.heavenhell.skill.Mastery;
import com.heavenhell.skill.Skill;
import com.heavenhell.skill.Skills;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;

/** Lo que enseña (o entrena): cada clase saca provecho de uno distinto. */
public class SkillTomeItem extends Item {

    public enum Type {
        GRIMOIRE, SCRIPTURE, GLYPHS, RELIC, VESTIGE;

        boolean serves(SystemClass cls) {
            return switch (this) {
                case GRIMOIRE -> cls == SystemClass.MAGE || cls == SystemClass.DARK_MAGE || cls == SystemClass.DIVINE_MAGE;
                case SCRIPTURE -> cls == SystemClass.SAINT || cls == SystemClass.EXORCIST;
                case GLYPHS -> cls == SystemClass.BARRIER_MASTER;
                case RELIC -> cls != SystemClass.NONE;
                case VESTIGE -> cls != SystemClass.NONE && !Skill.readsTomes(cls);
            };
        }
    }

    private static final int VESTIGE_FEATS = 12;

    private final Type type;

    public SkillTomeItem(Type type, Properties properties) {
        super(properties);
        this.type = type;
    }

    /** El que le corresponde a ese jugador (una de cada cuatro veces, una reliquia). */
    public static ItemStack rewardFor(PlayerSystemData data, RandomSource random) {
        List<Skill> pending = pending(data);
        if (!pending.isEmpty() && random.nextInt(4) != 0) {
            // de las tres más accesibles, una
            return SkillGrimoireItem.of(pending.get(random.nextInt(Math.min(3, pending.size()))));
        }
        if (Type.VESTIGE.serves(data.getSystemClass())) {
            return new ItemStack(ModItems.tome(Type.VESTIGE));
        }
        return pending.isEmpty() ? new ItemStack(ModItems.tome(Type.RELIC))
                : SkillGrimoireItem.of(pending.get(random.nextInt(pending.size())));
    }

    /** Lo que ese jugador todavía puede sacar de un grimorio, de menor a mayor nivel. */
    private static List<Skill> pending(PlayerSystemData data) {
        return Skills.availableList(data.getSystemClass(), data.getSubclass()).stream()
                .filter(s -> s.getSource() == Skill.Source.TOME || s.getSource() == Skill.Source.RELIC)
                .filter(s -> !data.getLearned().contains(s.getId()))
                .sorted(Comparator.comparingInt(Skill::getUnlockLevel))
                .toList();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer server)) {
            return InteractionResultHolder.success(stack);
        }
        PlayerSystemData data = ModCapabilities.get(server);
        if (!type.serves(data.getSystemClass())) {
            return refuse(server, stack, "message.heavenhell.tome_wrong");
        }
        if (type == Type.VESTIGE) {
            Mastery.add(server, VESTIGE_FEATS);
        } else {
            List<Skill> pending = pending(data).stream()
                    .filter(s -> s.getSource() == (type == Type.RELIC ? Skill.Source.RELIC : Skill.Source.TOME))
                    .toList();
            if (pending.isEmpty()) {
                return refuse(server, stack, "message.heavenhell.tome_nothing");
            }
            ItemStack found = SkillGrimoireItem.of(pending.get(level.random.nextInt(Math.min(3, pending.size()))));
            if (!server.getInventory().add(found)) {
                server.drop(found, false);
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.8F);
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        return InteractionResultHolder.consume(stack);
    }

    private static InteractionResultHolder<ItemStack> refuse(ServerPlayer player, ItemStack stack, String key) {
        player.displayClientMessage(Component.translatable(key), true);
        return InteractionResultHolder.fail(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
}
