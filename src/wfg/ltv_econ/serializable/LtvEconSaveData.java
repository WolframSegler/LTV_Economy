package wfg.ltv_econ.serializable;

import static wfg.native_ui.util.Globals.settings;

import java.io.Serializable;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SectorAPI;

import wfg.ltv_econ.config.EconConfig;
import wfg.ltv_econ.economy.PlayerFactionSettings;
import wfg.ltv_econ.economy.engine.EconomyEngine;
import wfg.ltv_econ.economy.fleet.LtvEconFleetRouteManager;
import wfg.ltv_econ.economy.fleet.PatrolFleetRouteManager;
import wfg.ltv_econ.economy.raids.SystemDangerCache;
import wfg.ltv_econ.economy.registry.MarketFinanceRegistry;
import wfg.ltv_econ.economy.registry.WorkerPoolRegistry;
import wfg.ltv_econ.economy.registry.WorkerRegistry;

public class LtvEconSaveData implements Serializable {
    private static final String LtvEconSaveDataSerialID = "ltv_econ_save_data_id"; 
    private static LtvEconSaveData instance;

    // SERIALIZABLE DATA
    public final PlayerFactionSettings playerFactionSettings;
    public final WorkerRegistry workerRegistry;
    public final WorkerPoolRegistry poolRegistry;
    public final MarketFinanceRegistry financeRegistry;
    public final EconomyEngine economyEngine;
    public final LtvEconFleetRouteManager econRouteManager;
    public final PatrolFleetRouteManager patrolRouteManager;

    // NON-SERIALIZABLE DATA
    public transient SystemDangerCache systemDangerCache;

    private LtvEconSaveData() {
        instance = this;
        playerFactionSettings = new PlayerFactionSettings();
        workerRegistry = new WorkerRegistry();
        poolRegistry = new WorkerPoolRegistry();
        financeRegistry = new MarketFinanceRegistry();
        economyEngine = new EconomyEngine();
        econRouteManager = new LtvEconFleetRouteManager();
        patrolRouteManager = new PatrolFleetRouteManager();
    }
    
    private final void setTransientData() {
        systemDangerCache = new SystemDangerCache();
    }

    public static final LtvEconSaveData loadInstance(boolean forceRefresh, boolean newGame) {
        StaticData.resetData();

        final SectorAPI sector = Global.getSector();

        LtvEconSaveData data = (LtvEconSaveData) sector.getPersistentData().get(
            LtvEconSaveDataSerialID
        );

        if (data == null || forceRefresh) {
            data = new LtvEconSaveData();

            if (settings.isDevMode()) {
                Global.getLogger(EconomyEngine.class).info("LtvEconomySaveData constructed");
            }
        }
        data.setTransientData();
        instance = data;

        // SETUP
        if (EconConfig.ASSIGN_WORKERS_ON_LOAD || newGame) {
            data.economyEngine.fakeAdvanceWithAssignWorkers();
        } else {
            data.economyEngine.fakeAdvance();
        }

        { // SCRIPT REGISTRATION
            sector.getListenerManager().removeListenerOfClass(EconomyEngine.class);
            sector.removeTransientScriptsOfClass(SystemDangerCache.class);
            sector.removeTransientScriptsOfClass(EconomyEngine.class);
            sector.removeTransientScriptsOfClass(LtvEconFleetRouteManager.class);
            sector.removeTransientScriptsOfClass(PatrolFleetRouteManager.class);

            sector.getListenerManager().addListener(data.economyEngine, true);
            sector.addTransientScript(data.systemDangerCache); // must come before economyEngine
            sector.addTransientScript(data.economyEngine);
            sector.addTransientScript(data.econRouteManager);
            sector.addTransientScript(data.patrolRouteManager);
        }

        StaticData.loadData(data);

        return data;
    }

    public static final void saveInstance() {
        Global.getSector().getPersistentData().put(LtvEconSaveDataSerialID, instance);
    }

    public static final LtvEconSaveData instance() {
        if (instance == null) LtvEconSaveData.loadInstance(false, false);
        return instance;
    }

    public static boolean isInitialized() {
        return instance != null;
    }
}