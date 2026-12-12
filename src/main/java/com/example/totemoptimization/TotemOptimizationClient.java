package com.example.totemoptimization;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

import java.util.Random;

public class TotemOptimizationClient implements ClientModInitializer {

    private enum State { IDLE, WAIT, OPENED, CLOSING }

    private State state = State.IDLE;
    private boolean hadTotem = false;
    private int timer = 0;
    private int slot = -1;
    private final Random rng = new Random();

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null) {
            state = State.IDLE;
            hadTotem = false;
            return;
        }

        boolean offhandTotem = p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);

        switch (state) {
            case IDLE -> {
                if (hadTotem && !offhandTotem && findTotem(p) != -1) {
                    timer = 20 + rng.nextInt(21); // 1-2 сек
                    state = State.WAIT;
                }
                hadTotem = offhandTotem;
            }
            case WAIT -> {
                if (offhandTotem) { state = State.IDLE; return; }
                if (--timer > 0) return;
                if (mc.currentScreen != null) return;

                int idx = findTotem(p);
                if (idx == -1) { state = State.IDLE; hadTotem = false; return; }

                slot = idx < 9 ? idx + 36 : idx;
                mc.setScreen(new InventoryScreen(p));
                timer = 3 + rng.nextInt(4);
                state = State.OPENED;
            }
            case OPENED -> {
                if (--timer > 0) return;
                mc.interactionManager.clickSlot(
                        p.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, p);
                timer = 3 + rng.nextInt(3);
                state = State.CLOSING;
            }
            case CLOSING -> {
                if (--timer > 0) return;
                p.closeHandledScreen();
                state = State.IDLE;
                hadTotem = p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
            }
        }
    }

    private int findTotem(ClientPlayerEntity p) {
        for (int i = 0; i < 36; i++) {
            if (p.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) return i;
        }
        return -1;
    }
              }
