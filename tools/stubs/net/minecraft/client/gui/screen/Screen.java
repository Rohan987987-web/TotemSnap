package net.minecraft.client.gui.screen; import net.minecraft.text.Text; import net.minecraft.client.gui.Element;
public class Screen { public int width; public int height; protected Screen(Text t){} protected void init(){} protected <T extends Element> T addDrawableChild(T e){return e;} }
