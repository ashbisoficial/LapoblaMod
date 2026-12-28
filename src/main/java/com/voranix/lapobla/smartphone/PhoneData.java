package com.voranix.lapobla.smartphone;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/** Datos del telefono guardados con el mundo: nombres, contactos, mensajes, marketplace, noticias y alertas. */
public class PhoneData extends SavedData {
    private static final String NAME = "lapobla_phone";
    public static final int MAX_MESSAGES = 4000;
    public static final int MAX_NEWS = 40;
    public static final int MAX_ALERTS = 200;

    public record Msg(UUID from, UUID to, String text, long time) {}
    public static final class Listing {
        public int id;
        public UUID seller;
        public String sellerName;
        public ItemStack stack;
        public long price;
    }
    public record News(int id, String title, String text, String url, long time) {}
    public record Alert(String kind, String player, int x, int y, int z, String note, long time) {}

    public final Map<UUID, String> names = new HashMap<>();
    public final Map<UUID, LinkedHashSet<UUID>> contacts = new HashMap<>();
    public final List<Msg> messages = new ArrayList<>();
    public final Map<Integer, Listing> listings = new LinkedHashMap<>();
    public final List<News> news = new ArrayList<>();
    /** Red social: publicaciones (id, uid, name, text, time, likes[], comments[{n,t}]). */
    public ListTag social = new ListTag();
    public final List<Alert> alerts = new ArrayList<>();
    public final Map<UUID, CompoundTag> personal = new HashMap<>();
    public final Set<UUID> welcomed = new HashSet<>();
    public final Map<String, Long> prices = new HashMap<>();
    public static final Map<String, Long> DEFAULTS = Map.ofEntries(
            Map.entry("upgrade", 50_000L), Map.entry("maxprice", 100_000_000L), Map.entry("feepct", 0L), Map.entry("case_price", 5_000L),
            Map.entry("model_air", 60_000L), Map.entry("model_mini", 90_000L), Map.entry("model_pro", 150_000L),
            Map.entry("model_max", 220_000L), Map.entry("model_duo", 320_000L), Map.entry("model_fold", 380_000L), Map.entry("model_flip", 260_000L));
    public static final class ShopItem {
        public int id;
        public ItemStack stack;
        public long price;
    }
    public final Map<Integer, ShopItem> shop = new LinkedHashMap<>();

    public long price(String key) {
        return prices.getOrDefault(key, DEFAULTS.getOrDefault(key, com.voranix.lapobla.shop.ShopPrices.defaultOf(key)));
    }
    public int nextId = 1;

    public CompoundTag personal(UUID id) {
        return personal.computeIfAbsent(id, k -> new CompoundTag());
    }

    public static PhoneData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(PhoneData::load, PhoneData::new, NAME);
    }

    public Optional<UUID> findByName(String name) {
        for (Map.Entry<UUID, String> e : names.entrySet()) {
            if (e.getValue().equalsIgnoreCase(name.trim())) return Optional.of(e.getKey());
        }
        return Optional.empty();
    }

    public String nameOf(UUID id) {
        return names.getOrDefault(id, "?");
    }

    public void addMessage(UUID from, UUID to, String text) {
        messages.add(new Msg(from, to, text, System.currentTimeMillis()));
        while (messages.size() > MAX_MESSAGES) messages.remove(0);
        setDirty();
    }

    public static PhoneData load(CompoundTag tag) {
        PhoneData d = new PhoneData();
        d.nextId = Math.max(1, tag.getInt("nextId"));
        for (Tag t : tag.getList("names", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            try { d.names.put(UUID.fromString(c.getString("id")), c.getString("name")); } catch (IllegalArgumentException ignored) { }
        }
        for (Tag t : tag.getList("contacts", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            try {
                LinkedHashSet<UUID> set = new LinkedHashSet<>();
                for (Tag s : c.getList("list", Tag.TAG_STRING)) set.add(UUID.fromString(s.getAsString()));
                d.contacts.put(UUID.fromString(c.getString("owner")), set);
            } catch (IllegalArgumentException ignored) { }
        }
        for (Tag t : tag.getList("messages", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            try {
                d.messages.add(new Msg(UUID.fromString(c.getString("f")), UUID.fromString(c.getString("t")), c.getString("x"), c.getLong("time")));
            } catch (IllegalArgumentException ignored) { }
        }
        for (Tag t : tag.getList("listings", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            try {
                Listing l = new Listing();
                l.id = c.getInt("id");
                l.seller = UUID.fromString(c.getString("seller"));
                l.sellerName = c.getString("sellerName");
                l.stack = ItemStack.of(c.getCompound("stack"));
                l.price = c.getLong("price");
                if (!l.stack.isEmpty()) d.listings.put(l.id, l);
            } catch (IllegalArgumentException ignored) { }
        }
        for (Tag t : tag.getList("news", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.news.add(new News(c.getInt("id"), c.getString("title"), c.getString("text"), c.getString("url"), c.getLong("time")));
        }
        for (Tag t : tag.getList("alerts", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.alerts.add(new Alert(c.getString("kind"), c.getString("player"), c.getInt("x"), c.getInt("y"), c.getInt("z"), c.getString("note"), c.getLong("time")));
        }
        CompoundTag pr = tag.getCompound("prices");
        for (String k : pr.getAllKeys()) d.prices.put(k, pr.getLong(k));
        for (Tag t : tag.getList("shop", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            ShopItem it = new ShopItem();
            it.id = c.getInt("id"); it.price = c.getLong("price"); it.stack = ItemStack.of(c.getCompound("stack"));
            if (!it.stack.isEmpty()) d.shop.put(it.id, it);
        }
        for (Tag t : tag.getList("welcomed", Tag.TAG_STRING)) {
            try { d.welcomed.add(UUID.fromString(t.getAsString())); } catch (IllegalArgumentException ignored) { }
        }
        for (Tag t : tag.getList("personal", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            try { d.personal.put(UUID.fromString(c.getString("id")), c.getCompound("data")); } catch (IllegalArgumentException ignored) { }
        }
        d.social = tag.getList("social", Tag.TAG_COMPOUND);
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("nextId", nextId);
        ListTag n = new ListTag();
        names.forEach((k, v) -> { CompoundTag c = new CompoundTag(); c.putString("id", k.toString()); c.putString("name", v); n.add(c); });
        tag.put("names", n);
        ListTag ct = new ListTag();
        contacts.forEach((k, v) -> {
            CompoundTag c = new CompoundTag();
            c.putString("owner", k.toString());
            ListTag l = new ListTag();
            v.forEach(u -> l.add(net.minecraft.nbt.StringTag.valueOf(u.toString())));
            c.put("list", l);
            ct.add(c);
        });
        tag.put("contacts", ct);
        ListTag m = new ListTag();
        for (Msg x : messages) {
            CompoundTag c = new CompoundTag();
            c.putString("f", x.from().toString()); c.putString("t", x.to().toString()); c.putString("x", x.text()); c.putLong("time", x.time());
            m.add(c);
        }
        tag.put("messages", m);
        ListTag ls = new ListTag();
        for (Listing l : listings.values()) {
            CompoundTag c = new CompoundTag();
            c.putInt("id", l.id); c.putString("seller", l.seller.toString()); c.putString("sellerName", l.sellerName);
            c.put("stack", l.stack.save(new CompoundTag())); c.putLong("price", l.price);
            ls.add(c);
        }
        tag.put("listings", ls);
        ListTag nw = new ListTag();
        for (News x : news) {
            CompoundTag c = new CompoundTag();
            c.putInt("id", x.id()); c.putString("title", x.title()); c.putString("text", x.text()); c.putString("url", x.url()); c.putLong("time", x.time());
            nw.add(c);
        }
        tag.put("news", nw);
        ListTag al = new ListTag();
        for (Alert x : alerts) {
            CompoundTag c = new CompoundTag();
            c.putString("kind", x.kind()); c.putString("player", x.player()); c.putInt("x", x.x()); c.putInt("y", x.y()); c.putInt("z", x.z());
            c.putString("note", x.note()); c.putLong("time", x.time());
            al.add(c);
        }
        tag.put("alerts", al);
        CompoundTag pr = new CompoundTag();
        prices.forEach(pr::putLong);
        tag.put("prices", pr);
        ListTag sh = new ListTag();
        for (ShopItem it : shop.values()) {
            CompoundTag c = new CompoundTag();
            c.putInt("id", it.id); c.putLong("price", it.price); c.put("stack", it.stack.save(new CompoundTag()));
            sh.add(c);
        }
        tag.put("shop", sh);
        ListTag wl = new ListTag();
        welcomed.forEach(u -> wl.add(net.minecraft.nbt.StringTag.valueOf(u.toString())));
        tag.put("welcomed", wl);
        ListTag pl = new ListTag();
        personal.forEach((k, v) -> { CompoundTag c = new CompoundTag(); c.putString("id", k.toString()); c.put("data", v); pl.add(c); });
        tag.put("personal", pl);
        tag.put("social", social);
        return tag;
    }
}
