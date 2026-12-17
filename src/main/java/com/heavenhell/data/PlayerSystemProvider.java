package com.heavenhell.data;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PlayerSystemProvider implements ICapabilitySerializable<CompoundTag> {

    private final PlayerSystemData data = new PlayerSystemData();
    private LazyOptional<PlayerSystemData> optional = LazyOptional.of(() -> data);

    @NotNull
    @Override
    public <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ModCapabilities.PLAYER_DATA) {
            return optional.cast();
        }
        return LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return data.save();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        data.load(nbt);
    }

    /**
     * Forge invalida las capabilities cuando el jugador muere y se lo quita del mundo, justo antes del evento Clone.
     * Si el LazyOptional quedara invalidado para siempre, el Clone no podría leer los datos del jugador muerto y el
     * nuevo jugador explotaría al tickear ("Falta la capability"). Por eso, al invalidar se prepara uno nuevo para
     * cuando Forge reviva las capabilities.
     */
    public void invalidate() {
        optional.invalidate();
        optional = LazyOptional.of(() -> data);
    }
}
