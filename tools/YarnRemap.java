import org.objectweb.asm.*; import org.objectweb.asm.commons.*; import java.nio.file.*; import java.util.*;

public class YarnRemap {
    static Map<String,String> classMap = new HashMap<>();          // named -> inter
    static Map<String,String> members = new HashMap<>();           // named class + "." + named + " " + interDesc -> inter
    static Map<String,String> byName = new HashMap<>();            // named class + "." + named -> inter (any desc)
    static Map<String,String> supers = new HashMap<>();
    static java.util.Set<String> LOG = new java.util.TreeSet<>();

    static void parse(Path p) throws Exception {
        Deque<String[]> st = new ArrayDeque<>(); // [namedFull, interFull]
        for (String line : Files.readAllLines(p)) {
            int d = 0; while (d < line.length() && line.charAt(d) == '\t') d++;
            String[] t = line.substring(d).split(" ");
            while (st.size() > d) st.pop();
            if (t[0].equals("CLASS")) {
                String inter, named;
                if (d == 0) { inter = t[1]; named = t.length > 2 ? t[2] : t[1]; }
                else { String[] o = st.peek(); inter = o[1] + "$" + t[1]; named = o[0] + "$" + (t.length > 2 ? t[2] : t[1]); }
                classMap.put(named, inter); st.push(new String[]{named, inter});
            } else if (t[0].equals("FIELD") || t[0].equals("METHOD")) {
                String[] o = st.peek(); if (o == null) continue;
                String inter = t[1], named, desc;
                if (t.length >= 4) { named = t[2]; desc = t[3]; } else { named = t[1]; desc = t[2]; }
                if (inter.equals("<init>")) continue;
                members.put(o[0] + "." + named + " " + desc, inter);
                byName.put(o[0] + "." + named, inter);
            }
        }
    }

    public static void main(String[] a) throws Exception {
        try (var s = Files.list(Path.of(a[0]))) { for (Path p : (Iterable<Path>) s.filter(x -> x.toString().endsWith(".mapping"))::iterator) parse(p); }
        String P = "net/minecraft/";
        supers.put(P+"client/network/ClientPlayerEntity", P+"client/network/AbstractClientPlayerEntity");
        supers.put(P+"client/network/AbstractClientPlayerEntity", P+"entity/player/PlayerEntity");
        supers.put(P+"entity/player/PlayerEntity", P+"entity/LivingEntity");
        supers.put(P+"entity/LivingEntity", P+"entity/Entity");
        supers.put(P+"client/gui/widget/ButtonWidget", P+"client/gui/widget/PressableWidget");
        supers.put(P+"client/gui/widget/PressableWidget", P+"client/gui/widget/ClickableWidget");
        supers.put(P+"client/gui/screen/ingame/InventoryScreen", P+"client/gui/screen/ingame/HandledScreen");
        supers.put(P+"client/gui/screen/ingame/HandledScreen", P+"client/gui/screen/Screen");
        supers.put("hovertotem/mixin/HandledScreenMixin", P+"client/gui/screen/Screen");
        int[] miss = {0};
        Remapper r = new Remapper() {
            public String map(String n) { return classMap.getOrDefault(n, n); }
            String find(String owner, String name, String desc, boolean byNameOnly) {
                String interDesc = desc == null ? null : mapMethodDesc(desc);
                for (String c = owner; c != null; c = supers.get(c)) {
                    String v = byNameOnly ? byName.get(c + "." + name) : members.get(c + "." + name + " " + interDesc);
                    if (v != null) { LOG.add(classMap.getOrDefault(c, c) + " " + v); return v; }
                }
                return null;
            }
            public String mapMethodName(String owner, String name, String desc) {
                boolean mixinOwner = supers.containsKey(owner) && owner.startsWith("hovertotem/");
                if (name.startsWith("<") || (!owner.startsWith("net/minecraft/") && !mixinOwner)) return name;
                String v = find(owner, name, desc, false);
                if (v == null && mixinOwner) return name;   // own helper method
                if (v == null) { System.out.println("UNMAPPED METHOD " + owner + "." + name + desc); miss[0]++; return name; }
                return v;
            }
            public String mapFieldName(String owner, String name, String desc) {
                if (!owner.startsWith("net/minecraft/") && !supers.containsKey(owner)) return name;
                String interDesc = mapDesc(desc);
                for (String c = owner; c != null; c = supers.get(c)) {
                    String v = members.get(c + "." + name + " " + interDesc); if (v != null) { LOG.add(classMap.getOrDefault(c, c) + " " + v); return v; }
                }
                // enum constants / fields without own mapping keep their name
                System.out.println("UNMAPPED FIELD " + owner + "." + name + desc); miss[0]++; return name;
            }
            public String mapInvokeDynamicMethodName(String name, String desc) {
                String ret = Type.getReturnType(desc).getInternalName();
                if (!ret.startsWith("net/minecraft/")) return name;
                String v = find(ret, name, null, true);
                if (v == null) { System.out.println("UNMAPPED INDY " + ret + "." + name); miss[0]++; return name; }
                return v;
            }
        };
        Path in = Path.of(a[1]), out = Path.of(a[2]);
        try (var s = Files.walk(in)) {
            for (Path p : (Iterable<Path>) s.filter(x -> x.toString().endsWith(".class"))::iterator) {
                ClassReader cr = new ClassReader(Files.readAllBytes(p));
                ClassWriter cw = new ClassWriter(0);
                cr.accept(new ClassRemapper(cw, r), 0);
                Path o = out.resolve(in.relativize(p)); Files.createDirectories(o.getParent()); Files.write(o, cw.toByteArray());
            }
        }
        System.out.println("unmapped: " + miss[0]);
        Files.write(Path.of(a[3]), LOG);
    }
}
