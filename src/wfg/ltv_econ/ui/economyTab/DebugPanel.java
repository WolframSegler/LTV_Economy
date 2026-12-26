package wfg.ltv_econ.ui.economyTab;

import com.fs.starfarer.api.EveryFrameScript;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.impl.campaign.DebugFlags;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.campaign.CampaignClock;

import static wfg.native_ui.util.UIConstants.*;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static wfg.ltv_econ.constant.strings.LocalizedStrings.*;
import static wfg.native_ui.util.Globals.settings;

import org.apache.log4j.Logger;

import wfg.ltv_econ.economy.commodity.CommodityCell;
import wfg.ltv_econ.economy.commodity.CommodityDomain;
import wfg.ltv_econ.economy.engine.EconomyEngine;
import wfg.ltv_econ.economy.engine.EconomyInfo;
import wfg.ltv_econ.economy.fleet.ShipProductionManager;
import wfg.ltv_econ.economy.planning.ProductionMatrix;
import wfg.ltv_econ.economy.raids.SystemDangerCache;
import wfg.ltv_econ.industry.IndustryIOs;
import wfg.ltv_econ.industry.Manufacturing;
import wfg.ltv_econ.ui.economyTab.industryBalancer.IndustryBalancerHolo;
import wfg.native_ui.internal.ui.core.UIContainer;
import wfg.native_ui.ui.core.UIBuildableAPI;
import wfg.native_ui.ui.widget.Button;
import wfg.native_ui.ui.functional.CallbackRunnable;

public final class DebugPanel extends UIContainer implements UIBuildableAPI {
    private static final Logger logger = Global.getLogger(DebugPanel.class); 

    public static final int LABEL_W = 150;
    public static final int LABEL_H = 50;
    public static final int BUTTON_W = 250;
    public static final int BUTTON_H = 25;

    public DebugPanel(int width, int height) {
        super(width, height);

        buildUI();
    }

    public void buildUI() {
        final EconomyEngine engine = EconomyEngine.instance();

        final int SECTION_I = opad;

        { // SECTION I
        final LabelAPI debuOptions = settings.createLabel(
            str("uiTitleDebugOptions"), Fonts.INSIGNIA_VERY_LARGE);
        final int lblH = (int) debuOptions.computeTextHeight(str("uiTitleDebugOptions"));
        add(debuOptions).inTL(opad, SECTION_I);

        { // REFRESH MARKETS
            final CallbackRunnable<Button> run = (btn) -> {
                engine.refreshMarketsHard();
            };
            final Button button = new Button(BUTTON_W, BUTTON_H,
                str("uiBtnTitleRefreshMarkets"), Fonts.DEFAULT_SMALL, run
            );
            add(button).inTL(opad, SECTION_I + lblH + pad*2);

            button.tooltip.width = 400f;
            button.tooltip.builder = (tp, expanded) -> {
                tp.addPara(str("uiTpTxtRefreshMarkets"), pad);
            };
        }
        
        { // RECALCULATE WORKER ASSIGNMENTS
            final String btnText = str("uiAllocateWorkersBtnTxt");
            final CallbackRunnable<Button> run = (btn) -> {
                final long startTime = System.nanoTime();

                ProductionMatrix.invalidate();
                engine.fakeAdvanceWithAssignWorkers();

                final long endTime = System.nanoTime();
                final String time = ((endTime - startTime) / 1_000_000) + " " + str("uiMilliseconds");
                logger.info(str("uiElapsedTimeTxt") + time);
                btn.setText(btnText + " - " + time);
            };
            final Button button = new Button(BUTTON_W, BUTTON_H,
                btnText, Fonts.DEFAULT_SMALL, run
            );
            add(button).inTL(opad, SECTION_I + pad*4 + lblH + BUTTON_H);

            button.tooltip.builder = (tp, expanded) -> {
                tp.addPara(str("uiTpTxtAllocateWorkers"), pad);
            };
        }

        { // FAKE ADVANCE
            final String btnText = str("uiTitleFakeAdvance");
            final CallbackRunnable<Button> run = (btn) -> {                
                final long startTime = System.nanoTime();
                
                engine.fakeAdvance();

                final long endTime = System.nanoTime();
                final String time = ((endTime - startTime) / 1_000_000) + " " + str("uiMilliseconds");
                logger.info(str("uiElapsedTimeTxt") + time);
                btn.setText(btnText + " - " + time);
            };
            final Button button = new Button(BUTTON_W, BUTTON_H,
                btnText, Fonts.DEFAULT_SMALL, run
            );
            add(button).inTL(opad, SECTION_I + pad*6 + lblH + BUTTON_H*2);

            button.tooltip.builder = (tp, expanded) -> {
                tp.addPara(str("uiTpTxtFakeAdvance"), pad);
            };
        }

        { // REAL ADVANCE
            final String btnText = str("uiTitleRealAdvance");
            final CallbackRunnable<Button> run = (btn) -> {                
                final long startTime = System.nanoTime();
                
                engine.realAdvance();

                final long endTime = System.nanoTime();
                final String time = ((endTime - startTime) / 1_000_000) + " " + str("uiMilliseconds");
                logger.info(str("uiElapsedTimeTxt") + time);
                btn.setText(btnText + " - " + time);
            };
            final Button button = new Button(BUTTON_W, BUTTON_H,
                btnText, Fonts.DEFAULT_SMALL, run
            );
            add(button).inTL(opad, SECTION_I + pad*8 + lblH + BUTTON_H*3);

            button.setEnabled(DebugFlags.COLONY_DEBUG);

            button.tooltip.builder = (tp, expanded) -> {
                tp.addPara(str("uiTpTxtRealAdvance"), pad);
            };
        }

        { // LOG ALL COMMODITY CELLS
            final CallbackRunnable<Button> run = (btn) -> {
                final StringBuilder sb = new StringBuilder();
                sb.append("[\n");
                boolean first = true;
                for (CommodityDomain dom : engine.getComDomains()) {
                    for (CommodityCell cell : dom.getAllCells()) {
                        if (!first) {
                            sb.append(",\n");
                        }
                        sb.append(cell.toString());
                        first = false;
                    }
                }
                sb.append("\n]");
                logger.info(sb.toString());
            };
            final Button button = new Button(BUTTON_W, BUTTON_H,
                str("uiBtnTitleLogAllComCells"), Fonts.DEFAULT_SMALL, run
            );
            add(button).inTL(opad, SECTION_I + pad*10 + lblH + BUTTON_H*4);

            button.tooltip.builder = (tp, expanded) -> {
                tp.addPara(str("uiTpTxtLogAllComCells"), pad);
            };
        }

        { // LOG ECONOMY INFO
            final CallbackRunnable<Button> run = (btn) -> {
                engine.mLogger.logEconomySnapshot();
                engine.mLogger.logCreditsSnapshot();
            };
            final Button button = new Button(BUTTON_W, BUTTON_H,
                str("uiBtnTitleLogEconInfo"), Fonts.DEFAULT_SMALL, run
            );
            add(button).inTL(opad, SECTION_I + pad*12 + lblH + BUTTON_H*5);

            button.tooltip.builder = (tp, expanded) -> {
                tp.addPara(str("uiTpTxtLogEconInfo"), pad);
            };
        }

        { // LOG PLAYER MARKET DATA
            final CallbackRunnable<Button> run = (btn) -> {
                logger.info(engine.getMarketPopulationData().values());
            };
            final Button button = new Button(BUTTON_W, BUTTON_H,
                str("uiBtnTitleLogMarketPopData"), Fonts.DEFAULT_SMALL, run
            );
            add(button).inTL(opad, SECTION_I + pad*14 + lblH + BUTTON_H*6);
            button.tooltip.builder = (tp, expanded) -> {
                tp.addPara(str("uiTpTxtLogMarketPopData"), pad);
            };
        }

        { // INDUSTRY IO MAPS LOG
            final CallbackRunnable<Button> run = (btn) -> {
                IndustryIOs.logMaps();
            };
            final Button button = new Button(BUTTON_W, BUTTON_H,
                str("uiBtnTitleLogIndIO"), Fonts.DEFAULT_SMALL, run
            );
            add(button).inTL(opad, SECTION_I + pad*16 + lblH + BUTTON_H*7);

            button.tooltip.builder = (tp, expanded) -> {
                tp.addPara(str("uiTpTxtLogIndIO"), pad);
            };
        }

        { // SHIP ALLOCATION
            final String btnText = str("uiBtnTitleAllocateShips");
            final CallbackRunnable<Button> run = (btn) -> {                
                final long startTime = System.nanoTime();
                
                ShipProductionManager.planOrders(engine.getFactionShipInventory(Factions.HEGEMONY));

                final long endTime = System.nanoTime();
                final String time = ((endTime - startTime) / 1_000_000) + " " + str("uiMilliseconds");
                logger.info(str("uiElapsedTimeTxt") + time);
                btn.setText(btnText + " - " + time);
            };
            final Button button = new Button(BUTTON_W, BUTTON_H,
                btnText, Fonts.DEFAULT_SMALL, run
            );
            add(button).inTL(opad, SECTION_I + pad*18 + lblH + BUTTON_H*8);

            button.setEnabled(DebugFlags.COLONY_DEBUG);

            button.tooltip.builder = (tp, expanded) -> {
                tp.addPara(str("uiTpTxtAllocateShips"), pad);
            };
        }

        { // LOG MARKETS WITH MANUFACTURING
            final CallbackRunnable<Button> run = (btn) -> {
                final List<MarketAPI> markets = EconomyInfo.getMarketsCopy();
                markets.removeIf(m -> m.getIndustry(Manufacturing.id) == null);
                logger.info(markets.stream().map(m -> m.getName()).toList());
            };
            final Button button = new Button(BUTTON_W, BUTTON_H,
                str("uiBtnTitleLogMarketsWithManufacturing"), Fonts.DEFAULT_SMALL, run
            );
            add(button).inTL(opad, SECTION_I + pad*20 + lblH + BUTTON_H*9);
        }

        { // SHOW THE INDUSTRY BALANCER DIALOG
            final CallbackRunnable<Button> run = (btn) -> {
                final IndustryBalancerHolo holo = new IndustryBalancerHolo();
                holo.showBalancerDialog(true);
            };
            final Button button = new Button(BUTTON_W, BUTTON_H,
                str("uiBtnTitleIndustryBalancer"), Fonts.DEFAULT_SMALL, run
            );
            add(button).inTL(opad, SECTION_I + pad*22 + lblH + BUTTON_H*10);
        }

        { // LOG PRODUCTION MATRIX
            final CallbackRunnable<Button> run = (btn) -> ProductionMatrix.logProductionMatrix();
            final Button button = new Button(BUTTON_W, BUTTON_H,
                str("uiBtnTitleLogProdMatrix"), Fonts.DEFAULT_SMALL, run
            );
            add(button).inTL(opad, SECTION_I + pad*24 + lblH + BUTTON_H*11);
        }

        { // LOG ALL SCRIPTS AND THE TIME THEY NEED
            final CallbackRunnable<Button> run = (btn) -> {
                final ArrayList<EveryFrameScript> scripts = new ArrayList<>(Global.getSector().getScripts());
                scripts.addAll(Global.getSector().getTransientScripts());

                final float advanceT = CampaignClock.SECONDS_PER_GAME_DAY + 1f;
                final CampaignClock clock = (CampaignClock) Global.getSector().getClock();

                final DecimalFormat df = new DecimalFormat("0.000", DecimalFormatSymbols.getInstance(Locale.US));
                final StringBuilder sb = new StringBuilder(scripts.size() * 192);

                clock.advance(advanceT);
                for (final EveryFrameScript script : scripts) {
                    final long start = System.nanoTime();
                    try {
                        if (script instanceof SystemDangerCache) {
                            SystemDangerCache.sRunUnconditionally = true;
                        }
                        
                        script.advance(advanceT);

                        if (script instanceof SystemDangerCache) {
                            SystemDangerCache.sRunUnconditionally = false;
                        }
                    } catch (Throwable t) {}
                    final long end = System.nanoTime();
                    sb.append(script.getClass().getName()).append("  ")
                    .append(df.format((end - start) / 1_000_000d)).append(" ms\n");
                }
                clock.advance(-advanceT);
                logger.info(sb.toString());
            };
            final Button button = new Button(BUTTON_W, BUTTON_H,
                str("uiBtnTitleLogAllScriptsWithDuration"), Fonts.DEFAULT_SMALL, run
            );
            add(button).inTL(opad, SECTION_I + pad*26 + lblH + BUTTON_H*12);
        }  
        }
    }
}