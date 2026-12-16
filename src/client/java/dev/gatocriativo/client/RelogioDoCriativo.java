package dev.gatocriativo.client;

import dev.gatocriativo.registro.ModAttachments;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * O relógio do criativo, à direita da barra de itens (longe do nome do item segurado): ícone de relógio e o tempo que
 * falta, dourado, laranja no último minuto e piscando em vermelho nos últimos 10 s.
 */
public final class RelogioDoCriativo {
	private static final ItemStack RELOGIO = new ItemStack(Items.CLOCK);

	private RelogioDoCriativo() {}

	public static void desenhar(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || !Boolean.TRUE.equals(player.getAttached(ModAttachments.EM_CRIATIVO))) {
			return;
		}
		Long banco = player.getAttached(ModAttachments.BANCO);
		long segundos = banco == null ? 0L : banco / 20L;
		String relogio = segundos >= 3600
			? String.format("%d:%02d:%02d", segundos / 3600, segundos / 60 % 60, segundos % 60)
			: String.format("%d:%02d", segundos / 60, segundos % 60);
		int cor;
		if (segundos <= 10) {
			cor = (System.currentTimeMillis() / 250L) % 2 == 0 ? 0xFFFF5555 : 0xFFFFFFFF;
		} else if (segundos <= 60) {
			cor = 0xFFFFAA00;
		} else {
			cor = 0xFFFFD866;
		}
		int x = g.guiWidth() / 2 + 91 + 6;
		if (player.getMainArm() == HumanoidArm.LEFT && !player.getOffhandItem().isEmpty()) {
			x += 29; // a mão secundária fica desse lado
		}
		int y = g.guiHeight() - 19;
		g.item(RELOGIO, x, y);
		g.text(mc.font, Component.literal(relogio), x + 18, y + 4, cor, true);
	}
}
