package com.peropixel.sbadmins.moderation;

import com.peropixel.sbadmins.SBAdmins;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public final class ReportManager {
    private final SBAdmins plugin;
    private final List<Report> reports = new CopyOnWriteArrayList<>();
    private final AtomicInteger seq = new AtomicInteger(1);

    public ReportManager(SBAdmins plugin) { this.plugin = plugin; }

    public void load(List<Report> data) {
        reports.clear();
        reports.addAll(data);
        int max = 0;
        for (Report r : reports) max = Math.max(max, r.id());
        if (max >= seq.get()) seq.set(max + 1);
    }

    public List<Report> all() { return new ArrayList<>(reports); }

    public List<Report> open() {
        List<Report> out = new ArrayList<>();
        for (Report r : reports) if (r.open()) out.add(r);
        out.sort(Comparator.comparingInt(Report::id).reversed());
        return out;
    }

    public Report file(Player reporter, OfflinePlayer target, String reason) {
        Report r = new Report(seq.getAndIncrement(), reporter.getUniqueId(), reporter.getName(),
            target.getUniqueId(), target.getName() == null ? "unknown" : target.getName(),
            reason, System.currentTimeMillis(), true);
        reports.add(r);
        plugin.store().saveReports();
        plugin.store().saveState();
        plugin.audit().log(reporter, "REPORT", target.getName(), reason, "");
        return r;
    }

    public boolean close(int id) {
        for (Report r : reports) {
            if (r.id() == id && r.open()) {
                r.setOpen(false);
                plugin.store().saveReports();
                return true;
            }
        }
        return false;
    }

    public int nextId() { return seq.get(); }
    public void setNextId(int id) { if (id > 0) seq.set(id); }
}
