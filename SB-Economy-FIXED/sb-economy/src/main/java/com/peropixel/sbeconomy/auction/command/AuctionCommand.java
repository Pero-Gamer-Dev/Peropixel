package com.peropixel.sbeconomy.auction.command;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.auction.model.AuctionListing.ListingType;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.*;
public class AuctionCommand implements CommandExecutor, TabCompleter {
    private final SBEconomy plugin;
    public AuctionCommand(SBEconomy plugin){this.plugin=plugin;}
    @Override public boolean onCommand(CommandSender sender,Command cmd,String label,String[] args){
        if(!(sender instanceof Player p)){sender.sendMessage("§cPlayers only.");return true;}
        if(args.length==0||args[0].equalsIgnoreCase("open")){plugin.getAuctionHouseGUI().open(p);return true;}
        switch(args[0].toLowerCase()){
            case "sell" -> {
                if(args.length<2){p.sendMessage("§c/ah sell <price> [bin|auction]");return true;}
                double price;try{price=Double.parseDouble(args[1]);}catch(Exception e){p.sendMessage("§cInvalid price.");return true;}
                ListingType type=args.length>=3&&args[2].equalsIgnoreCase("auction")?ListingType.AUCTION:ListingType.BIN;
                ItemStack hand=p.getInventory().getItemInMainHand();
                if(hand.getType()==Material.AIR){p.sendMessage("§cHold an item to sell.");return true;}
                plugin.getAuctionManager().listItem(p,hand,type,price,86_400_000L);
            }
            case "cancel" -> {
                if(args.length<2){p.sendMessage("§c/ah cancel <listingId>");return true;}
                plugin.getAuctionManager().cancelListing(p,args[1]);
            }
            case "search" -> {
                if(args.length<2){p.sendMessage("§c/ah search <term>");return true;}
                String term=args[1].toLowerCase();
                p.sendMessage("§6--- §eAH Search: '"+args[1]+"' §6---");
                plugin.getAuctionManager().getActiveListings("ALL").stream()
                    .filter(l->l.getItem().getType().name().toLowerCase().contains(term)||l.getSellerName().toLowerCase().contains(term))
                    .forEach(l->p.sendMessage("  §e"+l.getListingId().substring(0,8)+"... §f"+l.getItem().getType().name()+" §7by §f"+l.getSellerName()+" §6"+String.format("%.0f",l.getEffectivePrice())+" coins"));
            }
            default -> p.sendMessage("§6Usage: §e/ah [open|sell|cancel|search]");
        }
        return true;
    }
    @Override public List<String> onTabComplete(CommandSender s,Command c,String a,String[] args){
        if(args.length==1)return List.of("open","sell","cancel","search").stream().filter(x->x.startsWith(args[0].toLowerCase())).toList();
        return List.of();
    }
}
