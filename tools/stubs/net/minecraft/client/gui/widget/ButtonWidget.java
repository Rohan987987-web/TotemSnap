package net.minecraft.client.gui.widget; import net.minecraft.text.Text;
public class ButtonWidget extends PressableWidget {
  public interface PressAction { void onPress(ButtonWidget b); }
  public static class Builder { public Builder dimensions(int a,int b,int c,int d){return this;} public ButtonWidget build(){return null;} }
  public static Builder builder(Text t, PressAction p){return null;}
}
