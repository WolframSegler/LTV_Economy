package wfg.ltv_econ.ui.marketInfo.dialogs;

import static wfg.native_ui.util.UIConstants.*;
import static wfg.ltv_econ.constant.strings.Income.*;
import static wfg.ltv_econ.constant.strings.LocalizedStrings.*;
import static wfg.native_ui.util.Globals.settings;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.impl.campaign.DebugFlags;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;

import wfg.ltv_econ.economy.commodity.CommodityDomain;
import wfg.ltv_econ.economy.engine.EconomyEngine;
import wfg.ltv_econ.economy.market.MarketPopulationData;
import wfg.ltv_econ.economy.registry.MarketFinanceRegistry;
import wfg.ltv_econ.economy.registry.MarketFinanceRegistry.MarketLedger;
import wfg.ltv_econ.intel.market.policies.MarketPolicy;
import wfg.native_ui.util.Arithmetic;
import wfg.native_ui.internal.ui.Side;
import wfg.native_ui.ui.Attachments;
import wfg.native_ui.ui.ComponentFactory;
import wfg.native_ui.ui.container.DockPanel;
import wfg.native_ui.ui.widget.Button;
import wfg.native_ui.ui.widget.Button.CutStyle;
import wfg.native_ui.ui.widget.RadioPanel;
import wfg.native_ui.ui.widget.RadioPanel.LayoutMode;
import wfg.native_ui.util.ArrayMap;
import wfg.native_ui.util.NativeUiUtils;
import wfg.native_ui.util.NumFormat;
import wfg.native_ui.util.NativeUiUtils.AnchorType;

public final class IncomeBreakdownDialog extends DockPanel {
    private static final int WIDTH = 420;
    private static final int GAP = 100;

    private final MarketAPI market;
    private boolean lastMonth = true;
    private boolean raw = false;
    private float scrollLen = 0f;

    public IncomeBreakdownDialog(final MarketAPI market) {
        super(Attachments.getCoreUI(), WIDTH, screenH - GAP * 2, Side.LEFT, 8);
        this.market = market;

        mOffsetY = GAP;
        mBgAlpha = 0.95f;

        buildUI();
    }

    @Override
    public void buildUI() {
        clearChildren();
        final LabelAPI title = settings.createLabel(str("uiTitleIncomeBreakdown"), Fonts.INSIGNIA_LARGE);
        add(title).inTL(0f, opad);

        final TooltipMakerAPI scrollPanel = ComponentFactory.createTooltip(WIDTH, true);

        final RadioPanel monthSwitch = new RadioPanel(110, 18, LayoutMode.HORIZONTAL)
            .addOption(str("uiPrevious"), lastMonth)
            .addOption(str("uiCurrent"), !lastMonth);
        monthSwitch.optionSelected = code -> {
            lastMonth = code == 0;
            scrollLen = scrollPanel.getExternalScroller().getYOffset();
            buildUI();
        };
        monthSwitch.buildUI();
        add(monthSwitch).inTR(opad - pad, opad);

        final Button rawToggle = new Button(60, 18, str("uiRawTxt"), Fonts.DEFAULT_SMALL, (btn) -> {
            scrollLen = 0f;
            raw = !raw;
            buildUI();
        });
        rawToggle.setCutStyle(CutStyle.ALL);
        rawToggle.setEnabled(DebugFlags.COLONY_DEBUG);
        if (!rawToggle.isEnabled()) {
            rawToggle.setShowTooltipWhileInactive(true);
            rawToggle.tooltip.width = 100f;
            rawToggle.tooltip.builder = (tp, expanded) -> {
                tp.addPara(str("uiDebugOnly"), 0f);
            };
            rawToggle.tooltip.positioner = (tp, e) -> {
                NativeUiUtils.anchorPanel(tp, rawToggle, AnchorType.LeftMid, opad);
            };
        }
        add(rawToggle).inTR(opad*2 + 110 - pad, opad);

        incomeBreakdownUI(scrollPanel);

        final int offset = opad + 30;
        final float scrollPanelH = mContentContainer.getHeight() - offset - opad;
        ComponentFactory.addTooltip(scrollPanel, scrollPanelH, true, mContentContainer).inTL(0f, offset);

        scrollPanel.getExternalScroller().setYOffset(Arithmetic.clamp(
            scrollLen, 0f, scrollPanel.getHeightSoFar() - scrollPanelH
        ));
    }

    private final void incomeBreakdownUI(final TooltipMakerAPI tp) {
        final MarketLedger ledger = MarketFinanceRegistry.instance().getLedger(market);
        final EconomyEngine engine = EconomyEngine.instance();
        final MarketPopulationData data = engine.getMarketPopulationData(market.getId());
        final ArrayList<CommodityDomain> domains = engine.getComDomains();
        final List<String> policyKeys = data != null ? MarketPolicy.getPolicyLedgerKeys(data) : Collections.emptyList();
        final FactionAPI faction = market.getFaction();
        final Color base = faction.getBaseUIColor();
        final Color dark = faction.getDarkUIColor();
        final float rowH = 20f;
        
        // DATA
        
        final ArrayList<String> allKeys = new ArrayList<>((lastMonth ? ledger.getAllLast() : ledger.getAllCurrent()).keySet());
        final ArrayList<Industry> industries = new ArrayList<>(market.getIndustries());
        final ArrayMap<String, Long> indIncomeMap = new ArrayMap<>(industries.size());
        final ArrayMap<String, Long> indUpkeepMap = new ArrayMap<>(industries.size());
        long totalIndustryIncome = 0l;
        long totalIndustryUpkeep = 0l;
        for (Industry ind : industries) {
            final String indID = ind.getSpec().getId();
            final String incKey = INDUSTRY_INCOME_KEY + indID;
            final long inc = lastMonth ? ledger.getLastMonth(incKey) : ledger.getCurrentMonth(incKey);
            totalIndustryIncome += inc;
            indIncomeMap.put(indID, inc);
            allKeys.remove(incKey);
            
            final String upKey = INDUSTRY_UPKEEP_KEY + indID;
            final long up = lastMonth ? ledger.getLastMonth(upKey) : ledger.getCurrentMonth(upKey);
            totalIndustryUpkeep += up;
            indUpkeepMap.put(indID, up);
            allKeys.remove(upKey);
        }
        industries.sort((i1, i2) -> Long.compare(
            indIncomeMap.getOrDefault(i2.getId(), 0l),
            indIncomeMap.getOrDefault(i1.getId(), 0l)
        ));
        long policyCosts = 0l;
        for (String key : policyKeys) {
            policyCosts += lastMonth ? ledger.getLastMonth(key) : ledger.getCurrentMonth(key);
            allKeys.remove(key);
        }

        allKeys.remove(WORKER_WAGES_KEY);
        allKeys.remove(FACTION_CREW_WAGES_KEY);
        allKeys.remove(FACTION_SHIP_PRODUCTION_KEY);
        allKeys.remove(TRADE_FLEET_SHIPMENT_KEY);
        allKeys.remove(COLONY_HAZARD_PAY_KEY);
        allKeys.remove(PLAYER_MARKET_TRANSACTION_KEY);
        allKeys.remove(INDEPENDENT_PATROL_COST_KEY);

        final long netIncome = lastMonth ? ledger.getNetLastMonth() : ledger.getNetCurrentMonth();
        final long grossIncome = lastMonth ? ledger.getIncomeLastMonth() : ledger.getIncomeCurrentMonth();
        final long grossExpense = lastMonth ? ledger.getExpenseLastMonth() : ledger.getExpenseCurrentMonth();
        final String indIncome = NumFormat.formatCreditAbs(totalIndustryIncome);
        final String indUpkeep = NumFormat.formatCreditAbs(totalIndustryUpkeep);
        final long exportIncome = engine.mInfo.getExportIncome(market, lastMonth);
        final long importExpense = engine.mInfo.getImportExpense(market, lastMonth);
        final long monthlyWages = lastMonth ? ledger.getLastMonth(WORKER_WAGES_KEY) : ledger.getCurrentMonth(WORKER_WAGES_KEY);
        final long factionShipsCrewWages = lastMonth ? ledger.getLastMonth(FACTION_CREW_WAGES_KEY) : ledger.getCurrentMonth(FACTION_CREW_WAGES_KEY);
        final long factionShipsProd = lastMonth ? ledger.getLastMonth(FACTION_SHIP_PRODUCTION_KEY) : ledger.getCurrentMonth(FACTION_SHIP_PRODUCTION_KEY);
        final long tradeFleetShipment = lastMonth ? ledger.getLastMonth(TRADE_FLEET_SHIPMENT_KEY) : ledger.getCurrentMonth(TRADE_FLEET_SHIPMENT_KEY);
        final long patrolFleetIndependent = lastMonth ? ledger.getLastMonth(INDEPENDENT_PATROL_COST_KEY) : ledger.getCurrentMonth(INDEPENDENT_PATROL_COST_KEY);
        final String policyCostStr = NumFormat.formatCreditAbs(policyCosts);
        final int incentive = (int) (lastMonth ? ledger.getLastMonth(COLONY_HAZARD_PAY_KEY) : ledger.getCurrentMonth(COLONY_HAZARD_PAY_KEY));
        final int sumbarketTransaction = (int) (lastMonth ? ledger.getLastMonth(PLAYER_MARKET_TRANSACTION_KEY) : ledger.getCurrentMonth(PLAYER_MARKET_TRANSACTION_KEY));

        // VISUALS

        tp.addTitle(lastMonth ? str("uiTitlePrevMonth") : str("uiTitleCurrMonth"), base);
        tp.addSpacer(opad);

        if (raw) {
        for (var entry : (lastMonth ? ledger.getAllLast() : ledger.getAllCurrent()).entrySet()) {
            final long value = entry.getValue();
            tp.addPara(entry.getKey() + ": %s", opad, (value < 0l ? negative : highlight), NumFormat.formatCreditAbs(value));
        }

        } else {
        tp.addPara(str("uiNetIncomePrefix"), opad, netIncome > 0l ? highlight : negative, NumFormat.formatCredit(netIncome));
        tp.addPara(str("uiGrossIncome"), opad, highlight, NumFormat.formatCreditAbs(grossIncome));
        tp.addPara(str("uiGrossExpense"), opad, negative, NumFormat.formatCreditAbs(grossExpense));

        tp.addSectionHeading(str("industriesTitle"), base, dark, Alignment.MID, opad);

        tp.addPara(str("uiIncomeWithValue"), opad, highlight, indIncome);
        tp.addPara(str("uiUpkeepWithValue"), opad, negative, indUpkeep);

        tp.beginTable(Global.getSector().getPlayerFaction(), rowH, new Object[] {
            str("uiTableIndustryTitle"), 220, str("uiTableIncomeTitle"), 90, str("uiTableUpkeepTitle"), 90
        });

        for (Industry ind : industries) {
            tp.addRow(
                Alignment.LMID, text_color,
                ind.getCurrentName(),
                Alignment.MID, highlight,
                NumFormat.formatCreditAbs(indIncomeMap.get(ind.getSpec().getId())),
                Alignment.MID, negative,
                NumFormat.formatCreditAbs(-indUpkeepMap.get(ind.getSpec().getId()))
            );
        }
        tp.addTable("", 0, pad);

        tp.addPara(str("uiTitleIncomeMult"), opad, highlight,
            Math.round(market.getIncomeMult().getModifiedValue() * 100f) + "%"
        );
        tp.addStatModGrid(WIDTH, 50f, opad, pad, market.getIncomeMult(), true, null);

        tp.addPara(str("uiTitleUpkeepMult"), opad, highlight,
            Math.round(market.getUpkeepMult().getModifiedValue() * 100f) + "%"
        );
        tp.addStatModGrid(
            WIDTH, 50f, opad, pad, market.getUpkeepMult(), true, null
        );

        tp.addPara(str("uiTpTxtMonthlyIncomeUpkeep3"), gray, opad);

        tp.addSectionHeading(str("importsExportsTitle"), base, dark, Alignment.MID, opad);
        
        tp.addPara(str("uiTitleExportIncome"), opad, highlight, NumFormat.formatCreditAbs(exportIncome));
        tp.addPara(str("uiTitleImportExpense"), opad, negative, NumFormat.formatCreditAbs(importExpense));

        if (exportIncome > 0l) {
            tp.beginTable(faction, rowH, str("uiTableCommodityTitle"), 220f, str("uiTableIncomeTitle"), 180f);
    
            domains.sort((c1, c2) ->
                Long.compare(
                    lastMonth ? ledger.getLastMonth(TRADE_EXPORT_KEY + c2.mComID) : ledger.getCurrentMonth(TRADE_EXPORT_KEY + c2.mComID),
                    lastMonth ? ledger.getLastMonth(TRADE_EXPORT_KEY + c1.mComID) : ledger.getCurrentMonth(TRADE_EXPORT_KEY + c1.mComID)
                )
            );
            for (CommodityDomain com : domains) {
                final String key = TRADE_EXPORT_KEY + com.mComID;
                final long income = lastMonth ? ledger.getLastMonth(key) : ledger.getCurrentMonth(key);
                allKeys.remove(key);
                if (income < 1) continue;

                tp.addRow(
                    Alignment.LMID, text_color, com.mSpec.getName(),
                    highlight, NumFormat.formatCreditAbs(income)
                );
            }

            tp.addTable(str("noExports"), 0, opad);
        }

        if (importExpense > 0l) {
            tp.beginTable(faction, rowH, str("uiTableCommodityTitle"), 220f, str("uiTableIncomeTitle"), 180f);

            domains.sort((c1, c2) ->
                Long.compare(
                    lastMonth ? ledger.getLastMonth(TRADE_IMPORT_KEY + c2.mComID) : ledger.getCurrentMonth(TRADE_IMPORT_KEY + c1.mComID),
                    lastMonth ? ledger.getLastMonth(TRADE_IMPORT_KEY + c1.mComID) : ledger.getCurrentMonth(TRADE_IMPORT_KEY + c2.mComID)
                )
            );
            for (CommodityDomain com : domains) {
                final String key = TRADE_IMPORT_KEY + com.mComID;
                final long expense = lastMonth ? -ledger.getLastMonth(key) : -ledger.getCurrentMonth(key);
                allKeys.remove(key);
                if (expense < 1l) continue;

                tp.addRow(
                    Alignment.LMID, text_color, com.mSpec.getName(),
                    negative, NumFormat.formatCreditAbs(expense)
                );
            }

            tp.addTable(str("noImports"), 0, opad);
        }

        tp.addSectionHeading(str("uiTitleWagesPopulation"), base, dark, Alignment.MID, opad);

        tp.addPara(getDesc(COLONY_HAZARD_PAY_KEY) + ": %s", opad, negative, NumFormat.formatCreditAbs(incentive));

        tp.addPara(getDesc(WORKER_WAGES_KEY) + ": %s", opad, negative, NumFormat.formatCreditAbs(monthlyWages));

        tp.addPara(getDesc(FACTION_CREW_WAGES_KEY) + ": %s", opad, negative, NumFormat.formatCreditAbs(factionShipsCrewWages));
        
        tp.addSectionHeading(str("uiTitleFactionExpenses"), base, dark, Alignment.MID, opad);

        tp.addPara(getDesc(FACTION_SHIP_PRODUCTION_KEY) + ": %s", opad, negative, NumFormat.formatCreditAbs(factionShipsProd));
        
        tp.addPara(getDesc(TRADE_FLEET_SHIPMENT_KEY) + ": %s", opad, negative, NumFormat.formatCreditAbs(tradeFleetShipment));

        tp.addPara(getDesc(INDEPENDENT_PATROL_COST_KEY) + ": %s", opad, negative, NumFormat.formatCreditAbs(patrolFleetIndependent));

        tp.addSectionHeading(str("uiTitlePolicyExpenses"), base, dark, Alignment.MID, opad);

        tp.addPara(str("uiTotalCostsPrefix"), opad, negative, policyCostStr);

        for (String key : policyKeys) {
            final long cost = lastMonth ? ledger.getLastMonth(key) : ledger.getCurrentMonth(key);
            if (cost == 0l) continue;

            final String desc = lastMonth ? ledger.getDescLastMonth(key) : ledger.getDescCurrentMonth(key);
            tp.addPara("  • " + desc + ": %s", opad, negative, NumFormat.formatCreditAbs(cost));
        }

        tp.addSectionHeading(str("uiTitleOtherTransactions"), base, dark, Alignment.MID, opad);

        if (sumbarketTransaction > 0l) {
            tp.addPara(getDesc(PLAYER_MARKET_TRANSACTION_KEY) + ": %s", opad, highlight,
                NumFormat.formatCreditAbs(sumbarketTransaction)
            );
        }

        for (String key : allKeys) {
            final long value = lastMonth ? ledger.getLastMonth(key) : ledger.getCurrentMonth(key);
            if (value == 0l) continue;

            final String desc = lastMonth ? ledger.getDescLastMonth(key) : ledger.getDescCurrentMonth(key);
            tp.addPara(desc + ": %s", opad, value < 0l ? negative : highlight, NumFormat.formatCreditAbs(value));
        }

        tp.addPara(str("ledgerRedistributionDisclaimer"), gray, opad);
        }
    }
}