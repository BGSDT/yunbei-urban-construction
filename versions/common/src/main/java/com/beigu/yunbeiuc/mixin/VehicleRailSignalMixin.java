package com.beigu.yunbeiuc.mixin;

import com.beigu.yunbeiuc.signal.mtr.RailSignalHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;



@Pseudo
@Mixin(targets = "org.mtr.core.data.Vehicle", remap = false)
public class VehicleRailSignalMixin {

    @Inject(method = "checkAndBlockSignal", at = @At("HEAD"), cancellable = true, require = 0)
    private void yunbeiuc$railSignalBlock(int index, @Coerce Object vehiclePositions,
                                          boolean reserve, boolean checkCurrentOnly,
                                          CallbackInfoReturnable<Boolean> cir) {
        if (RailSignalHook.isBlockedVehicle(this, index)) {
            cir.setReturnValue(true);
        }
    }
}
