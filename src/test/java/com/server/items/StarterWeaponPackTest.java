package com.server.items;

import static org.junit.Assert.*;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipInputStream;

import org.bukkit.Material;
import org.junit.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class StarterWeaponPackTest {
    private final Map<String, byte[]> files = new HashMap<>();

    private JsonObject json(String path) {
        assertTrue(path, files.containsKey(path));
        return JsonParser.parseString(new String(files.get(path), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test public void allItemStatesResolveInsideTheWeaponNamespace() throws Exception {
        String prefix = "assets/starter_weapons/";
        try (var zip = new ZipInputStream(getClass().getResourceAsStream("/starter-weapons.zip"))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (entry.isDirectory()) continue;
                assertTrue(entry.getName(), entry.getName().startsWith(prefix));
                files.put(entry.getName().substring(prefix.length()), zip.readAllBytes());
            }
        }
        assertEquals(7, files.keySet().stream().filter(s -> s.startsWith("items/")).count());
        Set<Integer> ids = new HashSet<>();
        for (StarterWeapon weapon : StarterWeapon.values()) {
            assertTrue(ids.add(weapon.id));
            String name = weapon.model.value();
            var item = json("items/" + name + ".json").getAsJsonObject("model");
            Set<String> models = new HashSet<>();
            collectModels(item, models);
            assertTrue(models.contains("starter_weapons:item/" + name + "/idle_00"));
            for (String model : models) {
                assertTrue(model, model.startsWith("starter_weapons:item/" + name));
                assertTrue(model, files.containsKey("models/" + model.split(":")[1] + ".json"));
            }
            var root = json("models/item/" + name + ".json");
            var display = root.getAsJsonObject("display");
            for (String context : List.of("gui", "firstperson_righthand", "firstperson_lefthand",
                    "thirdperson_righthand", "thirdperson_lefthand", "fixed", "ground")) {
                assertTrue(name + "/" + context, display.has(context));
            }
            for (var texture : root.getAsJsonObject("textures").entrySet()) {
                String path = texture.getValue().getAsString();
                assertTrue(path, files.containsKey("textures/" + path.split(":")[1] + ".png"));
            }

            var held = item.getAsJsonObject("fallback");
            assertEquals("minecraft:using_item", held.get("property").getAsString());
            var use = held.getAsJsonObject("on_true");
            if (weapon == StarterWeapon.CROSSBOW) {
                assertEquals(Material.CROSSBOW, weapon.material);
                assertEquals("minecraft:charge_type", item.get("property").getAsString());
                assertEquals("minecraft:crossbow/pull", use.get("property").getAsString());
            } else if (weapon == StarterWeapon.BOW) {
                assertEquals(Material.BOW, weapon.material);
                assertTrue(models.stream().anyMatch(s -> s.contains("/storm_")));
            } else {
                assertEquals("minecraft:use_duration", use.get("property").getAsString());
                var attack = held.getAsJsonObject("on_false");
                assertEquals("minecraft:cooldown", attack.get("property").getAsString());
                var observer = attack.getAsJsonObject("fallback");
                assertEquals(1, observer.get("index").getAsInt());
                var frames = attack.getAsJsonArray("entries");
                assertEquals(weapon.attackTicks, frames.size());
                for (int i = 0; i < weapon.attackTicks; i++) {
                    assertEquals(frames.get(frames.size() - i - 1).getAsJsonObject().get("model"),
                            observer.getAsJsonArray("entries").get(i).getAsJsonObject().get("model"));
                }
            }
        }
    }

    private void collectModels(JsonElement value, Set<String> models) {
        if (value.isJsonArray()) value.getAsJsonArray().forEach(child -> collectModels(child, models));
        if (!value.isJsonObject()) return;
        var node = value.getAsJsonObject();
        if (node.has("model") && node.get("model").isJsonPrimitive()) models.add(node.get("model").getAsString());
        else node.entrySet().forEach(e -> collectModels(e.getValue(), models));
    }
}
