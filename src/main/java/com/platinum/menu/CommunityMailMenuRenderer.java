package com.platinum.menu;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.util.List;
import java.util.Objects;

/** Presentation-only mailbox page renderer. */
public final class CommunityMailMenuRenderer {
    private CommunityMailMenuRenderer() {}
    public static void render(Inventory inventory, Snapshot snapshot, Context context) {
        Objects.requireNonNull(inventory); Objects.requireNonNull(snapshot); Objects.requireNonNull(context);
        for (int i=0;i<snapshot.messages().size();i++) {
            MessageEntry mail=snapshot.messages().get(i);
            inventory.setItem(9+i,context.button(mail.read()?Material.BOOK:Material.WRITABLE_BOOK,
                    context.legacy(NamedTextColor.YELLOW,"")+mail.subject(),
                    "From: "+mail.sender(),mail.body(),"Click to mark read."));
        }
        if(snapshot.page()>0) inventory.setItem(48,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Newer messages"));
        inventory.setItem(49,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Back"));
        if(snapshot.page()+1<snapshot.pageCount()) inventory.setItem(50,context.button(Material.ARROW,context.legacy(NamedTextColor.YELLOW,"")+"Older messages"));
        inventory.setItem(4,context.button(Material.PAPER,context.legacy(NamedTextColor.AQUA,"")+"Page "+(snapshot.page()+1)+"/"+snapshot.pageCount(),
                snapshot.totalMessages()+" messages in your mailbox."));
    }
    public record Snapshot(int page,int pageCount,int totalMessages,List<MessageEntry> messages) {
        public Snapshot {
            if(page<0||pageCount<1||page>=pageCount||totalMessages<0) throw new IllegalArgumentException("invalid mailbox page");
            messages=List.copyOf(Objects.requireNonNull(messages));
            if(messages.size()>36) throw new IllegalArgumentException("mailbox page exceeds capacity");
        }
    }
    public record MessageEntry(String subject,String sender,String body,boolean read) {
        public MessageEntry {
            if(subject==null||sender==null||body==null) throw new IllegalArgumentException("mail display fields are required");
        }
    }
    public interface Context { ItemStack button(Material material,String title,String... lore); String legacy(NamedTextColor color,String text); }
}
