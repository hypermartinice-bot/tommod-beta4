package de.tommod;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/** Hologramm mit dunkelblauem Hintergrund (Text-Display), nur in deinem eigenen Spiel. */
class Hologram {
    private static final int BACKGROUND = 0xE6050B1F;
    private static final float SCALE = 1.3f;
    private static int nextId = -790000;

    private Display.TextDisplay display;
    private ClientLevel level;
    private Vec3 anchor; // Unterkante
    private String shown = "";

    /** @param side Versatz nach rechts, falls schon ein anderes Hologramm davor steht */
    void update(Minecraft client, List<String> lines, double side) {
        if (client.level == null || client.player == null) {
            return;
        }
        if (client.level != level) {
            // Neue Welt oder Dimension: Hologramm neu vor dem Spieler aufstellen.
            display = null;
            level = client.level;
            Vec3 look = client.player.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
            // Nicht in eine Wand stellen: so weit weg wie möglich, solange dort Luft ist.
            double distance = 1.5;
            while (distance < 4 && level.getBlockState(BlockPos.containing(
                    client.player.position().add(flat.x * (distance + 0.5), 1.5, flat.z * (distance + 0.5)))).isAir()) {
                distance += 0.5;
            }
            anchor = client.player.position().add(flat.x * distance - flat.z * side, 0.6, flat.z * distance + flat.x * side);
        }
        if (display == null || display.isRemoved()) {
            display = new Display.TextDisplay(EntityType.TEXT_DISPLAY, level);
            display.setId(nextId--);
            shown = "";
            apply(String.join("\n", lines));
            level.addEntity(display);
        } else {
            apply(String.join("\n", lines));
        }
    }

    private void apply(String text) {
        if (text.equals(shown)) {
            return;
        }
        shown = text;
        CompoundTag tag = new CompoundTag();
        tag.putString("billboard", "center"); // dreht sich immer zu dir
        tag.putInt("background", BACKGROUND);
        tag.putInt("line_width", 300);
        CompoundTag brightness = new CompoundTag();
        brightness.putInt("block", 15);
        brightness.putInt("sky", 15);
        tag.put("brightness", brightness);
        CompoundTag transformation = new CompoundTag();
        transformation.put("translation", floats(0, 0, 0));
        transformation.put("left_rotation", floats(0, 0, 0, 1));
        transformation.put("scale", floats(SCALE, SCALE, SCALE));
        transformation.put("right_rotation", floats(0, 0, 0, 1));
        tag.put("transformation", transformation);

        display.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        // load() verwirft auf dem Client jeden Text, deshalb wird er direkt gesetzt.
        display.setText(Component.literal(text));
        // load() setzt die Position zurück, deshalb danach neu setzen.
        display.setPos(anchor.x, anchor.y, anchor.z);
        display.setOldPosAndRot();
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float value : values) {
            list.add(FloatTag.valueOf(value));
        }
        return list;
    }

    void remove() {
        if (level != null && display != null && !display.isRemoved()) {
            level.removeEntity(display.getId(), Entity.RemovalReason.DISCARDED);
        }
        display = null;
        level = null;
        shown = "";
    }
}
