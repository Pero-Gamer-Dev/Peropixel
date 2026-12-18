package com.peropixel.sbeconomy;

import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbcore.database.MySQLManager;
import com.peropixel.sbeconomy.api.EconomyAPI;
import com.peropixel.sbeconomy.bank.command.BankCommand;
import com.peropixel.sbeconomy.bank.command.DepositCommand;
import com.peropixel.sbeconomy.bank.command.LoanCommand;
import com.peropixel.sbeconomy.bank.command.WithdrawCommand;
import com.peropixel.sbeconomy.bank.database.BankRepository;
import com.peropixel.sbeconomy.bank.gui.BankGUI;
import com.peropixel.sbeconomy.bank.gui.BankLoanGUI;
import com.peropixel.sbeconomy.bank.gui.BankUpgradeGUI;
import com.peropixel.sbeconomy.bank.manager.BankManager;
import com.peropixel.sbeconomy.command.BalanceCommand;
import com.peropixel.sbeconomy.command.BaltopCommand;
import com.peropixel.sbeconomy.command.EcoCommand;
import com.peropixel.sbeconomy.command.PayCommand;
import com.peropixel.sbeconomy.database.SBCoreDataSourceProxy;
import com.peropixel.sbeconomy.database.TransactionRepository;
import com.peropixel.sbeconomy.listener.EconomyListener;
import com.peropixel.sbeconomy.manager.EconomyManager;
import org.bukkit.Bukkit;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Field;
import java.sql.SQLException;

/**
 * SB-Economy — the Peropixel SkyBlock economy plugin.
 *
 * <h2>Responsibilities</h2>
 * <ul>
 *   <li>Registers {@link EconomyAPI} in Bukkit's ServicesManager so any
 *       other plugin can use it without a compile-time dependency.</li>
 *   <li>Borrows SB-DatabaseCore's HikariCP pool to own the
 *       {@code sb_economy_transactions} table.</li>
 *   <li>Wraps SB-Core's coin cache methods with validation, atomicity,
 *       and async transaction logging.</li>
 *   <li>Provides {@code /balance}, {@code /pay}, {@code /eco}, and
 *       {@code /baltop} commands.</li>
 * </ul>
 *
 * <h2>Startup order</h2>
 * <ol>
 *   <li>Verify SB-DatabaseCore is present and connected.</li>
 *   <li>Extract SB-Core's {@link MySQLManager} via reflection to borrow the pool.</li>
 *   <li>Create {@link TransactionRepository} and the
 *       {@code sb_economy_transactions} table.</li>
 *   <li>Create {@link EconomyManager} and register it as {@link EconomyAPI}.</li>
 *   <li>Register listener + commands.</li>
 * </ol>
 */
public final class SBEconomy extends JavaPlugin {

    private TransactionRepository transactionRepository;
    private EconomyManager        economyManager;

    // Bank system
    private BankRepository  bankRepository;
    private BankManager     bankManager;
    private BankGUI         bankGUI;
    private BankUpgradeGUI  bankUpgradeGUI;
    private BankLoanGUI     bankLoanGUI;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        // ── 1. Verify SB-DatabaseCore ──────────────────────────────────
        if (!SBCoreProvider.isAvailable()) {
            getLogger().severe("SB-DatabaseCore is not available or not connected to MySQL.");
            getLogger().severe("SB-Economy requires SB-DatabaseCore. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // ── 2. Borrow MySQL pool from SB-Core ──────────────────────────
        MySQLManager mySQLManager = extractMySQLManager();
        if (mySQLManager == null) {
            getLogger().severe("Could not access SB-DatabaseCore's MySQL pool. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        SBCoreDataSourceProxy dataSource = new SBCoreDataSourceProxy(mySQLManager);

        // ── 3. Transaction repository + table ──────────────────────────
        transactionRepository = new TransactionRepository(this, dataSource);
        try {
            transactionRepository.createTable();
        } catch (SQLException ex) {
            getLogger().severe("Failed to create transaction table: " + ex.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // ── 4. Economy manager ─────────────────────────────────────────
        economyManager = new EconomyManager(this, transactionRepository);

        // Register as the EconomyAPI service
        Bukkit.getServicesManager().register(
                EconomyAPI.class, economyManager, this, ServicePriority.Normal);

        // ── 5. Listener ────────────────────────────────────────────────
        Bukkit.getPluginManager().registerEvents(new EconomyListener(this), this);

        // ── 6. Commands ────────────────────────────────────────────────
        registerCommand("balance", new BalanceCommand(this));
        registerCommand("pay",     new PayCommand(this));
        registerCommand("eco",     new EcoCommand(this));
        registerCommand("baltop",  new BaltopCommand(this));

        // ── Bank system ────────────────────────────────────────────────
        bankRepository = new BankRepository(this, dataSource);
        try {
            bankRepository.createTables();
        } catch (SQLException ex) {
            getLogger().severe("Failed to create bank tables: " + ex.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        bankManager    = new BankManager(this, bankRepository);
        bankManager.start();

        bankGUI        = new BankGUI(this);
        bankUpgradeGUI = new BankUpgradeGUI(this);
        bankLoanGUI    = new BankLoanGUI(this);

        Bukkit.getPluginManager().registerEvents(bankGUI,        this);
        Bukkit.getPluginManager().registerEvents(bankUpgradeGUI, this);
        Bukkit.getPluginManager().registerEvents(bankLoanGUI,    this);

        registerCommand("bank",     new BankCommand(this));
        registerCommand("deposit",  new DepositCommand(this));
        registerCommand("withdraw", new WithdrawCommand(this));
        registerCommand("loan",     new LoanCommand(this));

        getLogger().info("SB-Economy enabled. Currency: "
                + economyManager.getCurrencySymbol() + " "
                + economyManager.getCurrencyNamePlural());
    }

    @Override
    public void onDisable() {
        if (bankManager != null)     bankManager.stop();
        if (bankManager != null)     bankManager.saveAll();
        if (bankRepository != null)  bankRepository.shutdown();
        if (transactionRepository != null) transactionRepository.shutdown();
        Bukkit.getServicesManager().unregisterAll(this);
        getLogger().info("SB-Economy disabled.");
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

    public EconomyManager   getEconomyManager()   { return economyManager; }
    public BankManager      getBankManager()       { return bankManager; }
    public BankRepository   getBankRepository()    { return bankRepository; }
    public BankGUI          getBankGUI()           { return bankGUI; }
    public BankUpgradeGUI   getBankUpgradeGUI()    { return bankUpgradeGUI; }
    public BankLoanGUI      getBankLoanGUI()       { return bankLoanGUI; }

    // ------------------------------------------------------------------
    // Reflection helper — borrow MySQLManager from SB-Core
    // ------------------------------------------------------------------

    private MySQLManager extractMySQLManager() {
        try {
            Object apiImpl = SBCoreProvider.get();
            if (apiImpl == null) return null;

            Class<?> clazz = apiImpl.getClass();
            while (clazz != null) {
                try {
                    Field field = clazz.getDeclaredField("mySQLManager");
                    field.setAccessible(true);
                    Object value = field.get(apiImpl);
                    if (value instanceof MySQLManager manager) {
                        getLogger().info("Borrowed MySQL pool from SB-DatabaseCore.");
                        return manager;
                    }
                } catch (NoSuchFieldException ignored) {
                    clazz = clazz.getSuperclass();
                }
            }
            getLogger().severe("mySQLManager field not found in SB-Core implementation.");
        } catch (Exception ex) {
            getLogger().severe("Reflection error: " + ex.getMessage());
        }
        return null;
    }

    private void registerCommand(String name,
            org.bukkit.command.CommandExecutor executor) {
        var cmd = getCommand(name);
        if (cmd == null) {
            getLogger().warning("Command '" + name + "' not found in plugin.yml!");
            return;
        }
        cmd.setExecutor(executor);
        if (executor instanceof org.bukkit.command.TabCompleter tc) {
            cmd.setTabCompleter(tc);
        }
    }
}
