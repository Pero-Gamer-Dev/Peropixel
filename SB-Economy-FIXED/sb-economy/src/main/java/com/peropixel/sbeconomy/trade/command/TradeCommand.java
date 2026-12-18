package com.peropixel.sbeconomy.trade.command;

import com.peropixel.sbeconomy.SBEconomy;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import java.util.*;
public class TradeCommand implements CommandExecutor, TabCompleter {
    private final SBEconomy plugin;
    public TradeCommand(SBEconomy plugin){this.plugin=plugin;}
    @Override public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args){
        if(!(sender instanceof Player p)){sender.sendMessage("§cPlayers only.");return true;}
        if(args.length==0){p.sendMessage("§6Usage: §e/trade <player> | accept | decline | cancel");return true;}
        switch(args[0].toLowerCase()){
            case "accept"  -> plugin.getTradeManager().acceptTrade(p);
            case "decline" -> plugin.getTradeManager().declineTrade(p);
            case "cancel"  -> plugin.getTradeManager().cancelIfOpen(p.getUniqueId());
            default -> {
                Player target=Bukkit.getPlayer(args[0]);
                if(target==null){p.sendMessage("§c✦ Player '"+args[0]+"' not found.");return true;}
                plugin.getTradeManager().sendTradeRequest(p,target);
            }
        }
        return true;
    }
    @Override public List<String> onTabComplete(CommandSender s, Command c, String a, String[] args){
        if(args.length==1){
            List<String> opts=new ArrayList<>(List.of("accept","decline","cancel"));
            Bukkit.getOnlinePlayers().forEach(p->opts.add(p.getName()));
            return opts.stream().filter(x->x.toLowerCase().startsWith(args[0].toLowerCase())).toList();
        }
        return List.of();
    }
}
