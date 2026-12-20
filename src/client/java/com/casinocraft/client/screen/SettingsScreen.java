package com.casinocraft.client.screen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Edits the server's casinocraft.json as a flat list of fields. Only admins (or the
 * singleplayer owner) get this screen; the server checks again on save.
 */
public class SettingsScreen extends CasinoScreen {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int ROWS = 8, ROW_H = 17, LIST_Y = 46;

    /** One editable leaf: a primitive, or a whole array of primitives as comma separated text. */
    private static final class Field {
        final List<Object> path;
        final JsonElement original;
        String value;
        boolean bad;

        Field(List<Object> path, JsonElement original, String value) {
            this.path = path;
            this.original = original;
            this.value = value;
        }

        String label() {
            if (path.size() == 2 && ("currency".equals(path.get(0)) || "prices".equals(path.get(0)))) {
                Identifier id = Identifier.tryParse((String) path.get(1));
                var item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
                String name = item == null ? (String) path.get(1) : new ItemStack(item).getHoverName().getString();
                return ("currency".equals(path.get(0)) ? "Value of " : "Price of ") + name;
            }
            if (path.size() == 2 && ("general".equals(path.get(0)) || "permissions".equals(path.get(0)))) {
                String key = (String) path.get(1);
                return switch (key) {
                    case "intoxicationDuration" -> "Drink & smoke effect length (x)";
                    case "gunDamage" -> "Gun damage (x)";
                    case "shopPriceMultiplier" -> "Shop price multiplier (x)";
                    case "giveHandbookToHost" -> "Give the host a handbook";
                    case "generateStrips" -> "Generate Vegas strips";
                    case "stripAtSpawn" -> "New worlds get a strip by spawn";
                    case "shopkeeperNameTags" -> "Shopkeeper name tags";
                    case "noHostileSpawns" -> "No monster spawns on casino & strip lots";
                    default -> words(key);
                };
            }
            if (path.size() == 3 && "lottery".equals(path.get(0))) {
                return "prizes".equals(path.get(2)) ? "Prizes (cherry ... crown)" : "Chances (cherry ... crown)";
            }
            List<Object> p = path.size() > 0 && "odds".equals(path.get(0)) ? path.subList(1, path.size()) : path;
            if (p.size() == 1) {
                return switch ((String) p.get(0)) {
                    case "minBet" -> "Minimum bet";
                    case "maxBet" -> "Maximum bet";
                    default -> words((String) p.get(0));
                };
            }
            String section = switch (String.valueOf(p.get(0))) {
                case "threeCardPoker" -> "3 Card Poker";
                case "craplessCraps" -> "Crapless";
                case "videoPoker" -> "Video Poker";
                case "bigSix" -> "Big Six";
                default -> words(String.valueOf(p.get(0)));
            };
            String key = String.valueOf(p.get(1));
            if (p.size() == 3 && p.get(2) instanceof Integer i) {
                if (key.equals("weights")) return section + ": reel " + (i + 1) + " weights";
                if (key.equals("pays")) return section + ": pays, " + i + " spot" + (i == 1 ? "" : "s");
                return section + ": " + words(key) + " " + i;
            }
            String text = section + ": " + words(key);
            return text.replace("Lottery: ", "Tickets: ").replace("Loans: ", "Loan shark: ");
        }

        static String words(String camel) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < camel.length(); i++) {
                char c = camel.charAt(i);
                boolean boundary = i > 0 && (Character.isUpperCase(c)
                        || (Character.isDigit(c) != Character.isDigit(camel.charAt(i - 1))));
                if (boundary) b.append(' ');
                b.append(b.length() == 0 ? Character.toUpperCase(c) : Character.toLowerCase(c));
            }
            return b.toString().replace(" and ", " & ");
        }
    }

    private final List<Field> all = new ArrayList<>();
    private final List<Field> fields = new ArrayList<>();
    private final List<String> tabs = new ArrayList<>();
    private String tab = "general";

    private static String tabLabel(String key) {
        return switch (key) {
            case "general" -> "General";
            case "permissions" -> "Permissions";
            case "odds" -> "Games & Odds";
            case "currency" -> "Cashier";
            case "prices" -> "Shop Prices";
            case "boss" -> "Jose";
            case "heist" -> "Bank Heist";
            case "loans" -> "Loan Shark";
            case "lottery" -> "Tickets";
            case "combat" -> "Combat & Police";
            case "crowd" -> "Crowd";
            default -> Field.words(key);
        };
    }

    private void filter() {
        fields.clear();
        for (Field f : all) if (tab.equals(f.path.get(0))) fields.add(f);
    }
    private String sourceJson = "";
    private JsonObject root = new JsonObject();
    private int scroll;

    public SettingsScreen(BlockPos pos) {
        super("settings", pos, Component.literal("Vegas Nights Settings"));
    }

    @Override
    protected void onState(boolean first) {
        String json = data.getStringOr("json", "");
        if (json.isEmpty() || json.equals(sourceJson)) return;
        sourceJson = json;
        all.clear();
        tabs.clear();
        try {
            root = JsonParser.parseString(json).getAsJsonObject();
            for (String k : List.of("general", "permissions", "odds", "currency", "prices")) if (root.has(k)) tabs.add(k);
            root.remove("configVersion"); // bookkeeping, not a setting
            for (String k : root.keySet()) if (!tabs.contains(k) && root.get(k).isJsonObject()) tabs.add(k);
            flatten(root, new ArrayList<>());
        } catch (RuntimeException e) {
            message = "Could not read settings";
        }
        if (!tabs.isEmpty() && !tabs.contains(tab)) tab = tabs.get(0);
        filter();
        scroll = Math.max(0, Math.min(scroll, fields.size() - ROWS));
    }

    private void flatten(JsonElement e, List<Object> path) {
        if (e.isJsonObject()) {
            for (var en : e.getAsJsonObject().entrySet()) {
                List<Object> p = new ArrayList<>(path);
                p.add(en.getKey());
                flatten(en.getValue(), p);
            }
        } else if (e.isJsonArray()) {
            JsonArray a = e.getAsJsonArray();
            boolean primitive = true;
            for (JsonElement x : a) primitive &= x.isJsonPrimitive();
            if (primitive) {
                List<String> parts = new ArrayList<>();
                for (JsonElement x : a) parts.add(x.getAsString());
                all.add(new Field(path, e, String.join(", ", parts)));
            } else {
                for (int i = 0; i < a.size(); i++) {
                    if (path.size() == 3 && "keno".equals(path.get(1)) && i == 0) continue;
                    List<Object> p = new ArrayList<>(path);
                    p.add(i);
                    flatten(a.get(i), p);
                }
            }
        } else if (e.isJsonPrimitive()) {
            all.add(new Field(path, e, e.getAsString()));
        }
    }

    @Override
    protected void addWidgets() {
        // Tabs wrap onto a second row when they don't fit across the panel.
        int tx = left + 12, ty = top + 19;
        for (String t : tabs) {
            String label = tabLabel(t);
            int w = font.width(label) + 10;
            if (tx + w > left + W - 12) {
                tx = left + 12;
                ty += 12;
            }
            var b = button(label, tx, ty, w, () -> {
                tab = t;
                scroll = 0;
                filter();
                rebuildWidgets();
            });
            b.setHeight(11);
            b.active = !t.equals(tab);
            tx += w + 2;
        }
        for (int r = 0; r < ROWS && r + scroll < fields.size(); r++) {
            Field f = fields.get(r + scroll);
            if (f.original.isJsonPrimitive() && f.original.getAsJsonPrimitive().isBoolean()) {
                boolean on = Boolean.parseBoolean(f.value.trim());
                var b = button(on ? "On" : "Off", left + 176, top + LIST_Y + r * ROW_H - 1, 50, () -> {
                    f.value = Boolean.toString(!Boolean.parseBoolean(f.value.trim()));
                    rebuildWidgets();
                });
                b.setMessage(Component.literal(on ? "§aOn" : "§cOff"));
                continue;
            }
            EditBox box = new EditBox(font, left + 176, top + LIST_Y + r * ROW_H, 130, 14, Component.literal(f.label()));
            box.setMaxLength(512);
            box.setValue(f.value);
            box.moveCursorToStart(false);
            box.setTextColor(f.bad ? 0xFFFF6060 : 0xFFE0E0E0);
            box.setResponder(v -> {
                f.value = v;
                f.bad = false;
            });
            addRenderableWidget(box);
        }
        int by = top + 190;
        button("▲", left + 14, by, 20, () -> scroll(-ROWS)).active = scroll > 0;
        button("▼", left + 36, by, 20, () -> scroll(ROWS)).active = scroll + ROWS < fields.size();
        button("Save", left + 150, by, 48, this::save);
        button("Defaults", left + 202, by, 54, () -> {
            sourceJson = "";
            send("reset");
        });
        button("Close", left + 260, by, 46, this::onClose);
    }

    private void scroll(int d) {
        int max = Math.max(0, fields.size() - ROWS);
        int ns = Math.max(0, Math.min(max, scroll + d));
        if (ns != scroll) {
            scroll = ns;
            rebuildWidgets();
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (dy != 0) scroll(dy > 0 ? -1 : 1);
        return true;
    }

    private static JsonElement parseLeaf(JsonElement original, String text) {
        String t = text.trim();
        if (original.isJsonArray()) {
            JsonArray out = new JsonArray();
            JsonArray o = original.getAsJsonArray();
            JsonElement sample = o.isEmpty() ? new JsonPrimitive(0) : o.get(0);
            if (!t.isEmpty()) for (String part : t.split(",")) out.add(parseLeaf(sample, part));
            return out;
        }
        JsonPrimitive p = original.getAsJsonPrimitive();
        if (p.isBoolean()) {
            if (t.equalsIgnoreCase("true") || t.equalsIgnoreCase("false")) return new JsonPrimitive(Boolean.parseBoolean(t.toLowerCase()));
            throw new IllegalArgumentException("true or false");
        }
        if (p.isNumber()) {
            String num = p.getAsString();
            if (num.contains(".") || num.contains("e") || num.contains("E")) return new JsonPrimitive(Double.parseDouble(t));
            return new JsonPrimitive(Long.parseLong(t));
        }
        return new JsonPrimitive(t);
    }

    private void save() {
        JsonObject copy = root.deepCopy();
        int bad = 0;
        for (Field f : all) {
            try {
                JsonElement v = parseLeaf(f.original, f.value);
                set(copy, f.path, v);
                f.bad = false;
            } catch (RuntimeException e) {
                f.bad = true;
                bad++;
            }
        }
        if (bad > 0) {
            for (Field f : all) if (f.bad) {
                tab = (String) f.path.get(0);
                filter();
                break;
            }
            message = bad + " field" + (bad == 1 ? " is" : "s are") + " not valid (shown in red)";
            messageTicks = 100;
            rebuildWidgets();
            return;
        }
        CompoundTag t = new CompoundTag();
        t.putString("json", GSON.toJson(copy));
        sourceJson = "";
        send("save", t);
    }

    private static void set(JsonObject root, List<Object> path, JsonElement v) {
        JsonElement cur = root;
        for (int i = 0; i < path.size() - 1; i++) {
            Object k = path.get(i);
            cur = k instanceof Integer n ? cur.getAsJsonArray().get(n) : cur.getAsJsonObject().get((String) k);
        }
        Object last = path.get(path.size() - 1);
        if (last instanceof Integer n) cur.getAsJsonArray().set(n, v);
        else cur.getAsJsonObject().add((String) last, v);
    }

    @Override
    protected void renderGame(GuiGraphics g, int mx, int my, float pt) {
        if (fields.isEmpty()) {
            g.drawCenteredString(font, "Loading settings...", left + W / 2, top + 90, GREY);
            return;
        }
        for (int r = 0; r < ROWS && r + scroll < fields.size(); r++) {
            Field f = fields.get(r + scroll);
            int y = top + LIST_Y + r * ROW_H;
            drawFit(g, f.label(), left + 14, y + 3, 158, f.bad ? RED : WHITE, false);
        }
        g.drawString(font, (scroll + 1) + "-" + Math.min(fields.size(), scroll + ROWS) + " of " + fields.size(), left + 62, top + 194, GREY, false);
    }

    private String tail(String s, int w) {
        int i = 0;
        while (i < s.length() && font.width(s.substring(i)) > w) i++;
        return s.substring(i);
    }
}
