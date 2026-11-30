package net.minecraft.client.gui.screen.ingame; import net.minecraft.client.gui.screen.Screen; import net.minecraft.screen.slot.Slot; import net.minecraft.text.Text;
public abstract class HandledScreen<T> extends Screen { protected Slot focusedSlot; protected HandledScreen(Text t){super(t);} }
