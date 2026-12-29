package com.electrifiedded.anomaly_rephased.client;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.text.TextComponentString;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** The "Limbo" terminal opened by /wsserver: type a word, get its answer. */
public class GuiLimbo extends GuiScreen {
    static final Map<String, String> ANSWERS = new HashMap<>();
    static {
        ANSWERS.put("afterlife", "THERE IS NOTHING");
        ANSWERS.put("paradise", "NOT FOR YOU");
        ANSWERS.put("origin", "IT WAS ALWAYS HERE");
        ANSWERS.put("minecraft", "A CAGE");
        ANSWERS.put("anomaly", "WE ARE WATCHING");
        ANSWERS.put("shadows", "BEHIND YOU");
        ANSWERS.put("thunder", "THE SKY IS CROSSED");
        ANSWERS.put("internet", "NO SIGNAL");
        ANSWERS.put("dreams", "DO NOT SLEEP");
        ANSWERS.put("limbo", "YOU ARE HERE");
        ANSWERS.put("mind", "IT IS NOT YOURS");
    }
    GuiTextField field;
    String reply = "";

    @Override
    public void initGui() {
        field = new GuiTextField(0, fontRenderer, width / 2 - 100, height / 2 - 10, 200, 20);
        field.setFocused(true);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == 28) {
            String a = ANSWERS.get(field.getText().trim().toLowerCase());
            reply = a != null ? a : "UNKNOWN";
            field.setText("");
        } else if (key == 1) mc.displayGuiScreen(null);
        else field.textboxKeyTyped(c, key);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawRect(0, 0, width, height, 0xFF000000);
        field.drawTextBox();
        drawCenteredString(fontRenderer, reply, width / 2, height / 2 + 20, 0xFFAA0000);
        drawCenteredString(fontRenderer, "LIMBO", width / 2, height / 2 - 40, 0xFF555555);
    }

    @Override public boolean doesGuiPauseGame() { return false; }
}
