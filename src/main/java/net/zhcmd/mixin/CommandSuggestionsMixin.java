package net.zhcmd.mixin;

import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.suggestion.Suggestions;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.util.FormattedCharSequence;
import net.zhcmd.ZhCommandClient;
import net.zhcmd.translate.TextNormalizer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(CommandSuggestions.class)
abstract class CommandSuggestionsMixin {

	@Shadow
	@Final
	private EditBox input;

	@Shadow
	@Final
	private List<FormattedCharSequence> commandUsage;

	@Inject(method = "updateUsageInfo", at = @At("HEAD"), cancellable = true)
	private void zhcmd$hideChineseParseError(ParseResults<? extends SuggestionContext> parse,
			Suggestions suggestions, CallbackInfo ci) {
		if (ZhCommandClient.hidesParseError(this.input.getValue())) {
			this.commandUsage.clear();
			ci.cancel();
		}
	}

	@Inject(method = "formatText", at = @At("HEAD"), cancellable = true)
	private static void zhcmd$keepChineseWhite(ParseResults<?> parse, String text, int offset,
			CallbackInfoReturnable<FormattedCharSequence> cir) {
		if (ZhCommandClient.isEnabled()
				&& parse != null && TextNormalizer.hasChinese(parse.getReader().getString())) {
			cir.setReturnValue(null);
		}
	}
}
