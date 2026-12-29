package atlas.mixin;

import atlas.AtlasNames;
import net.minecraft.client.multiplayer.SessionSearchTrees;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.stream.Stream;

/** Creative and recipe book search index these lines; add the other language's names to them. */
@Mixin(SessionSearchTrees.class)
public abstract class SearchNamesMixin {
    @Inject(method = "getTooltipLines", at = @At("RETURN"), cancellable = true)
    private static void atlas$otherLanguage(CallbackInfoReturnable<Stream<String>> cir) {
        cir.setReturnValue(cir.getReturnValue()
                .flatMap(line -> Stream.concat(Stream.of(line), AtlasNames.extra(line).stream())));
    }
}
