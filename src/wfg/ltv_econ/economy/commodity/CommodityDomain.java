package wfg.ltv_econ.economy.commodity;

import static wfg.ltv_econ.constant.strings.Income.*;
import static wfg.native_ui.util.Globals.settings;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.fs.starfarer.api.campaign.econ.CommoditySpecAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.util.Misc;
import com.fs.starfarer.api.util.Pair;
import com.fs.starfarer.campaign.econ.Market;

import wfg.ltv_econ.config.EconConfig;
import wfg.ltv_econ.constant.EconomyConstants;
import wfg.ltv_econ.constant.TradeWeights;
import wfg.ltv_econ.economy.PlayerFactionSettings;
import wfg.ltv_econ.economy.commodity.BasePriceCalculator.TransactionDirection;
import wfg.ltv_econ.economy.engine.EconomyInfo;
import wfg.ltv_econ.economy.market.MarketTradeDisruptionData;
import wfg.ltv_econ.economy.registry.MarketFinanceRegistry;
import wfg.ltv_econ.serializable.LtvEconSaveData;
import wfg.native_ui.util.Arithmetic;
import wfg.native_ui.util.ArrayMap;

public class CommodityDomain implements Serializable {
    private static final double MIN_TRADE_AMOUNT = 5d;

    public final String mComID;
    public transient CommoditySpecAPI mSpec;

    private final ArrayMap<String, CommodityCell> mCells = new ArrayMap<>(EconomyConstants.econCommodityIDs.size());
    // TODO replace with ArrayList after update
    private final List<ComTradeFlow> mTradeFlows = new ArrayList<>(EconomyInfo.getMarketsCount());
    private InformalExchangeNode mInformalNode;

    private float[] mTradeVolumeHistory = new float[EconConfig.HISTORY_LENGTH];
    private long[] mCreditActivityHistory = new long[EconConfig.HISTORY_LENGTH];
    private int mHistoryIndex = 0;

    public CommodityDomain(String comID) {
        this.mComID = comID;
        mInformalNode = new InformalExchangeNode(comID);
    
        readResolve();
    }

    public Object readResolve() {
        resizeHistoryArrays();

        mSpec = settings.getCommoditySpec(mComID);

        return this;
    }

    public final void advance() {
        mCells.values().forEach(CommodityCell::advance);

        mHistoryIndex = (mHistoryIndex + 1) % EconConfig.HISTORY_LENGTH;
    }

    public final void reset() {
        mCells.values().forEach(CommodityCell::reset);

        mTradeVolumeHistory[mHistoryIndex] = 0f;
        mCreditActivityHistory[mHistoryIndex] = 0l;
    }

    public final void update() {
        mCells.values().forEach(CommodityCell::update);
    }

    public final void addMarket(String marketID) {
        mCells.putIfAbsent(marketID, new CommodityCell(mComID, marketID));
    }

    public final void removeMarket(String marketID) {
        mCells.remove(marketID);
    }

    public final CommodityCell getCell(String marketID) {
        return mCells.get(marketID);
    }

    public final Collection<CommodityCell> getAllCells() {
        return mCells.values();
    }

    public final Map<String, CommodityCell> getCellsMap() {
        return mCells;
    }

    public final ArrayList<CommodityCell> getSortedByProduction(int listSize) {
        return mCells.values().stream()
            .filter(cell -> cell.getProduction(true) > 0)
            .sorted((a, b) -> Float.compare(
                b.getProduction(true), a.getProduction(true)
            )).limit(listSize)
            .collect(Collectors.toCollection(ArrayList::new));
    }

    public final ArrayList<CommodityCell> getSortedByTargetQuantum(int listSize) {
        return mCells.values().stream()
            .filter(cell -> cell.getTargetQuantum(true) > 0f)
            .sorted((a, b) -> Float.compare(
                b.getTargetQuantum(true), a.getTargetQuantum(true)
            )).limit(listSize)
            .collect(Collectors.toCollection(ArrayList::new));
    }

    public static final boolean canBeAnImporter(final MarketAPI market) {
        return ((Market) market).isAllowImport() && canTrade(market);
    }

    public static final boolean canBeAnExporter(final MarketAPI market) {
        return ((Market) market).isAllowExport() && canTrade(market);
    }

    public static final boolean canTrade(final MarketAPI market) {
        return !market.isPlanetConditionMarketOnly() && market.hasSpaceport();
    }

    public final ArrayList<CommodityCell> getImporters() {
        final ArrayList <CommodityCell> importers = new ArrayList<>(32);

        for (CommodityCell cell : mCells.values()) {
            if (!canBeAnImporter(cell.mMarket)) continue;
            if (MarketTradeDisruptionData.shouldSuspendTrade(cell.mMarket)) continue;
            if (cell.computeImportAmount() > 0d) importers.add(cell);
        }

        return importers;
    }

    public final ArrayList<CommodityCell> getExporters() {
        final ArrayList <CommodityCell> exporters = new ArrayList<>(32);

        for (CommodityCell cell : mCells.values()) {
            if (!canBeAnExporter(cell.mMarket)) continue;
            if (MarketTradeDisruptionData.shouldSuspendTrade(cell.mMarket)) continue;
            if (cell.computeExportAmount() > 0d) exporters.add(cell);
        }

        return exporters;
    }

    public final InformalExchangeNode getInformalNode() {
        return mInformalNode;
    }

    public final List<ComTradeFlow> getTradeFlows() {
        return mTradeFlows;
    }

    public final List<ComTradeFlow> getSanitizedTradeFlows() {
        mTradeFlows.removeIf(f -> f.exporter == null || f.importer == null);
        return mTradeFlows;
    }

    public final float getTradeVolumeHistory() {
        float total = 0f;
        for (int i = 0; i < mTradeVolumeHistory.length; i++) total += mTradeVolumeHistory[i];
        return total;
    }

    public final long getCreditActivityHistory() {
        long total = 0l;
        for (int i = 0; i < mCreditActivityHistory.length; i++) total += mCreditActivityHistory[i];
        return total;
    }

    public final void createFormalTradeFlows() {
        final MarketFinanceRegistry registry = MarketFinanceRegistry.instance();
        final PlayerFactionSettings facSettings = LtvEconSaveData.instance().playerFactionSettings;
        final ArrayList<CommodityCell> importers = getImporters();
        final ArrayList<CommodityCell> exporters = getExporters();
        final Map<CommodityCell, Double> cycleAllocated = new HashMap<>(importers.size());

        mTradeFlows.clear();

        final int pairCount = importers.size() * exporters.size();

        final int[] pairScores = new int[pairCount];
        final int[] indices = new int[pairCount];

        for (int expInd = 0; expInd < exporters.size(); expInd++) {
            for (int impInd = 0; impInd < importers.size(); impInd++) {
                final CommodityCell exporter = exporters.get(expInd);
                final CommodityCell importer = importers.get(impInd);

                { // ABORT CONDITIONS
                    if (exporter.mMarket.getFaction().getRelationship(importer.mMarket.getFactionId()) <
                        EconConfig.MIN_RELATION_TO_TRADE
                    ) { continue;}
        
                    if (exporter.mMarket.isPlayerOwned()^importer.mMarket.isPlayerOwned()) {
                        final String tradingFactionID = exporter.mMarket.isPlayerOwned() ?
                            importer.mMarket.getFaction().getId() : exporter.mMarket.getFaction().getId();
        
                        if (facSettings.embargoedFactions.contains(tradingFactionID)) {
                            continue;
                        }
                    }
                }

                pairScores[expInd * importers.size() + impInd] = computePairScore(exporter, importer);
            }
        }

        for (int i = 0; i < indices.length; i++) indices[i] = i;
        radixSortIndices(indices, pairScores);

        float tradeVolume = 0f;
        long tradeCreditActivity = 0l;

        for (int i = 0; i < indices.length; i++) {
            final Pair<CommodityCell, CommodityCell> expImp = getPairFromIndex(
                indices[i], exporters, importers
            );

            final CommodityCell expCell = expImp.one;
            final CommodityCell impCell = expImp.two;

            final double exportableRemaining = expCell.computeExportAmount();
            final double deficitRemaining = impCell.computeImportAmount() - cycleAllocated.getOrDefault(impCell, 0d);

            if (exportableRemaining < MIN_TRADE_AMOUNT || deficitRemaining < MIN_TRADE_AMOUNT) continue;

            final boolean sameFaction = expCell.mMarket.getFaction().equals(impCell.mMarket.getFaction());
            final double amountToSend = Math.min(exportableRemaining, deficitRemaining);

            final double exporterPrice = expCell.getUnitPriceForTrade(TransactionDirection.ENTITY_SELLING, (long)amountToSend);
            final double importerPrice = impCell.getUnitPriceForTrade(TransactionDirection.ENTITY_BUYING, (long)amountToSend);
            final double unitPrice = (exporterPrice + importerPrice) / 2d;
            final double price = unitPrice * amountToSend;

            if (sameFaction) {
                impCell.mInFactionImports += amountToSend;
                expCell.mInFactionExports += amountToSend;
            } else {
                impCell.mGlobalImports += amountToSend;
                expCell.mGlobalExports += amountToSend;
            }
            expCell.addStoredAmount(-amountToSend);
            cycleAllocated.merge(impCell, amountToSend, Double::sum);

            final long credits = (long) (sameFaction ? price * EconConfig.FACTION_EXCHANGE_MULT : price);
            tradeCreditActivity += credits;
            tradeVolume += amountToSend;

            mTradeFlows.add(new ComTradeFlow(
                expCell.mMarket, impCell.mMarket, amountToSend, credits, sameFaction
            ));

            registry.getLedger(expCell.marketID).add(TRADE_EXPORT_KEY + mComID, credits, String.format(getDesc(TRADE_EXPORT_KEY), mSpec.getName()));
            registry.getLedger(impCell.marketID).add(TRADE_IMPORT_KEY + mComID, -credits, String.format(getDesc(TRADE_IMPORT_KEY), mSpec.getName()));
        }

        mTradeVolumeHistory[mHistoryIndex] += tradeVolume;
        mCreditActivityHistory[mHistoryIndex] += tradeCreditActivity;
    }

    public final void informalTrade() {
        mInformalNode.updateBeforeTrade();

        final MarketFinanceRegistry registry = MarketFinanceRegistry.instance();
        final ArrayList<CommodityCell> exporters = getExporters();
        final ArrayList<CommodityCell> importers = getImporters();

        final float sumImportable;
        final float sumExportable;
        {
            float demand = 0f;
            float excess = 0f;
            for (CommodityCell cell : exporters) excess += cell.computeExportAmount();
            for (CommodityCell cell : importers) demand += cell.computeImportAmount();

            sumImportable = demand;
            sumExportable = excess;
        }

        float tradeVolume = 0f;
        long tradeCreditActivity = 0l;

        if (sumExportable < 1f) return;
        for (CommodityCell exporter : exporters) {
            final double exportable = exporter.computeExportAmount();
            final float share = (float) (exportable / sumExportable);
            final float amount = Math.min((float) exportable, share * mInformalNode.imports);
            final int price = (int) (exporter.getUnitPriceForTrade(TransactionDirection.ENTITY_SELLING, (int)amount)
                * mInformalNode.priceMultImporting * amount * (1f + exporter.mMarket.getTariff().getModifiedValue() * mInformalNode.tariffEnforcementImporting)
            );

            exporter.mInformalExports += amount;
            tradeVolume += amount;
            tradeCreditActivity += price;
            
            registry.getLedger(exporter.marketID).add(TRADE_EXPORT_KEY + mComID, price, String.format(getDesc(TRADE_EXPORT_KEY), mSpec.getName()));
        }

        if (sumImportable < 1f) return;
        for (CommodityCell importer : importers) {
            final double importable = importer.computeImportAmount();
            final float share = (float) (importable / sumImportable);
            final float amount = Math.min((float) importable, importer.getInformalImportMods()
                .computeEffective(share * mInformalNode.exports));
            final int price = (int) (importer.getUnitPriceForTrade(TransactionDirection.ENTITY_BUYING, (int)amount)
                * mInformalNode.priceMultExporting * amount * (1f + importer.mMarket.getTariff().getModifiedValue() * mInformalNode.tariffEnforcementExporting)
            );

            importer.mInformalImports += amount;
            tradeCreditActivity += price;
            
            registry.getLedger(importer.marketID).add(TRADE_IMPORT_KEY + mComID, -price, String.format(getDesc(TRADE_IMPORT_KEY), mSpec.getName()));
        }

        mTradeVolumeHistory[mHistoryIndex] += tradeVolume;
        mCreditActivityHistory[mHistoryIndex] += tradeCreditActivity;
    }

    private static final Pair<CommodityCell, CommodityCell> getPairFromIndex(int index, ArrayList<CommodityCell> exporters,     
        ArrayList<CommodityCell> importers
    ) {
        final int numImporters = importers.size();
        final int exporterIndex = index / numImporters;
        final int importerIndex = index % numImporters;

        return new Pair<>(exporters.get(exporterIndex), importers.get(importerIndex));
    }

    /**
     * Sorts the indices array in-place based on pairScores using radix sort with radix = 256.
     * Descending order: highest score first.
     */
    private static final void radixSortIndices(int[] indices, int[] pairScores) {
        final int n = indices.length;
        final int[] output = new int[n];

        int maxScore = 0;
        for (int i = 0; i < n; i++) {
            if (pairScores[indices[i]] > maxScore) maxScore = pairScores[indices[i]];
        }

        final int[] count = new int[256];
        int shift = 0;

        while ((maxScore >> shift) != 0) {
            for (int i = 0; i < 256; i++) count[i] = 0;

            for (int i = 0; i < n; i++) {
                int byteVal = (pairScores[indices[i]] >> shift) & 0xFF;
                count[byteVal]++;
            }

            for (int i = 254; i >= 0; i--) {
                count[i] += count[i + 1];
            }

            for (int i = 0; i < n; i++) {
                int byteVal = (pairScores[indices[i]] >> shift) & 0xFF;
                int pos = count[byteVal] - 1;
                output[pos] = indices[i];
                count[byteVal]--;
            }

            System.arraycopy(output, 0, indices, 0, n);

            shift += 8;
        }
    }

    private static final int computePairScore(CommodityCell exporter, CommodityCell importer) {
        final MarketAPI expMarket = exporter.mMarket;
        final MarketAPI impMarket = importer.mMarket;

        int score = 0;

        if (impMarket.getFaction().equals(expMarket.getFaction())) {
            score += TradeWeights.IN_FACTION;
        }

        score += relationFactor(expMarket, impMarket) * TradeWeights.POLITICAL;

        score += accessibilityFactor(expMarket, impMarket) * TradeWeights.ACCESSIBILITY;

        score += distanceFactor(expMarket, impMarket) * TradeWeights.DISTANCE;

        score += sizeFactor(impMarket) * TradeWeights.MARKET_SIZE;

        score += priceFactor(importer) * TradeWeights.LOCAL_PRICE;

        return score;
    }

    private static final float relationFactor(MarketAPI exporter, MarketAPI importer) {
        final float rel = exporter.getFaction().getRelationship(importer.getFaction().getId()); // [-1,1]
        final float relNorm = (rel + 1f) / 2f;
        final float weight = (float) Math.pow(relNorm, 1.7f);
        return weight; // [0,1]
    }

    private static final float accessibilityFactor(MarketAPI exporter, MarketAPI importer) {
        final float expValue = accessibilityFactor(exporter) * 0.3f;
        final float impValue = accessibilityFactor(importer) * 0.7f;
        return expValue + impValue;
    }

    public static final float accessibilityFactor(MarketAPI market) {
        return smoothAroundOne(market.getAccessibilityMod().computeEffective(0f));
    }

    private static final float smoothAroundOne(float value) {
        if (value == 1f) return 1f;
        if (value > 1f) {
            return 1f + (float)Math.pow(value - 1f, 0.8f);  // diminishing growth
        } else {
            return 1f - (float)Math.pow(1f - value, 1.4f);  // harsher penalty
        }
    }

    private static final float priceFactor(CommodityCell importer) {

        final float price = importer.getUnitPrice(TransactionDirection.NEUTRAL, 1);
        final float base = importer.mSpec.getUnmodifiedBasePrice();

        final float diff = price / base - 1f; // e.g. 0.5 means 50% above base, -0.5 means 50% below
        final float scaled = diff >= 0 ? (float) Math.sqrt(diff) : (float) -Math.sqrt(-diff);

        return (Arithmetic.clamp(scaled, -1f, 1f) + 1f) / 2f; // [0,1]
    }

    private static final float distanceFactor(MarketAPI exporter, MarketAPI importer) {
        final float dist = Misc.getDistanceLY(importer.getLocationInHyperspace(), exporter.getLocationInHyperspace());

        // Map size in vanilla is 82*52 LY
        final int maxDistance = 100; // max map diagonal

        final float normalized = Math.min(dist / maxDistance, 1f);
        final float alpha = 0.6f; // less harsh in mid-range

        final float score = 1f - (float) Math.pow(Math.sqrt(normalized), alpha); // [0, 1]
        return score;
    }

    public static final float sizeFactor(MarketAPI exporter) {
        return (float) Math.sqrt(exporter.getSize() / (float) 10f);
    }

    private final void resizeHistoryArrays() {
        final int newLen = EconConfig.HISTORY_LENGTH;
        final int oldLen = mTradeVolumeHistory.length;
        final int head = (mHistoryIndex - 1 + oldLen) % oldLen;

        if (newLen == oldLen) return;

        final float[] newVolume = new float[newLen];
        final long[] newCredit = new long[newLen];

        int copied = 0;
        int idx = head;

        while (copied < newLen) {
            newVolume[copied] = mTradeVolumeHistory[idx];
            newCredit[copied] = mCreditActivityHistory[idx];
            copied++;

            idx = (idx - 1 + oldLen) % oldLen;
            if (idx == head) break;
        }

        mTradeVolumeHistory = newVolume;
        mCreditActivityHistory = newCredit;
        mHistoryIndex = (copied == newLen) ? 0 : copied;
    }
}