package wfg.ltv_econ.submarket;

import static wfg.ltv_econ.constant.strings.Income.PLAYER_MARKET_TRANSACTION_KEY;
import static wfg.ltv_econ.constant.strings.Income.getDesc;
import static wfg.native_ui.util.Globals.settings;

import java.util.Random;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CargoStackAPI;
import com.fs.starfarer.api.campaign.PlayerMarketTransaction;
import com.fs.starfarer.api.campaign.SubmarketPlugin;
import com.fs.starfarer.api.campaign.econ.CommodityOnMarketAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.econ.SubmarketAPI;
import com.fs.starfarer.api.impl.campaign.submarkets.OpenMarketPlugin;

import wfg.ltv_econ.config.EconConfig;
import wfg.ltv_econ.economy.commodity.CommodityCell;
import wfg.ltv_econ.economy.engine.EconomyEngine;
import wfg.ltv_econ.economy.registry.MarketFinanceRegistry;
import wfg.ltv_econ.serializable.LtvEconSaveData;
import wfg.native_ui.util.Arithmetic;

public final class SubmarketHelpers {
    private SubmarketHelpers() {};

    public static final int getStockpileLimit(
        CommodityOnMarketAPI com, MarketAPI market,
        SubmarketAPI submarket, boolean invertStability
    ) {
        final Random random = new Random(
            market.getId().hashCode() +
            submarket.getSpecId().hashCode() +
            Global.getSector().getClock().getMonth() * 170000
        );

        final float limit = getBaseStockpileLimit(com, market.getId());
        final float randFactor = 0.9f + 0.2f * random.nextFloat();
        final float stabilityRaw = invertStability ?
            1f - market.getStabilityValue() / 10f :
            market.getStabilityValue() / 10f;
        final float stabilityFactor = 0.25f + 0.75f * stabilityRaw;

        return (int) Math.max(0f, limit * randFactor * stabilityFactor);
    }

	public static final float getBaseStockpileLimit(CommodityOnMarketAPI com, String marketID) {
		if (!LtvEconSaveData.isInitialized() || EconomyEngine.instance().getComCell(com.getId(), marketID) == null) {
			return OpenMarketPlugin.getBaseStockpileLimit(com);
		}
		return computeBaseStockpileLimit(com.getId(), marketID);
	}
    
    public static final float LTV_ECON_UNIT_MULT_BASE = 0.4f;
	public static final float LTV_ECON_UNIT_MULT_EXTRA = 2f;
	public static final float LTV_ECON_UNIT_MULT_PRODUCTION = 1.5f;
	public static final float LTV_ECON_UNIT_MULT_IMPORTS = 1.2f;
	public static final float LTV_ECON_UNIT_MULT_DEFICIT = 0.8f;

	private static final float STOCKPILE_BASELINE = 800f;
	private static final float RATIO_EXP = 0.5f;
	private static final float STOCKPILE_SCALE_MIN = 0.01f;
	private static final float STOCKPILE_SCALE_MAX = 4f;
	
	public static final float computeBaseStockpileLimit(String comID, String marketID) {
		final EconomyEngine engine = EconomyEngine.instance();
        final CommodityCell cell = engine.getComCell(
            comID, marketID
        );

		final float prod = cell.getProduction(true);
        final float target = cell.getTargetQuantum(true);
		final float imports = cell.getTotalImports() / EconConfig.TRADE_INTERVAL;

        final float demandMetLocally = Math.min(prod, target);
        final float demandMetViaTrade = (float) Math.min(imports, target - demandMetLocally);
        final float demandUnmet = target - demandMetLocally - demandMetViaTrade;

		final float base = Math.max(1f, Math.max(prod + imports, target));

		final float impRatio = imports / base;
		final float prodRatio = prod / base;
		final float extraRatio = Math.max(0f, prod - target) / base;
		final float defRatio = demandUnmet / base;

		final float mult = 1f
			+ impRatio  * LTV_ECON_UNIT_MULT_IMPORTS
			+ prodRatio * LTV_ECON_UNIT_MULT_PRODUCTION
			+ extraRatio * LTV_ECON_UNIT_MULT_EXTRA
			- defRatio  * LTV_ECON_UNIT_MULT_DEFICIT
		;

		final float baseLinear = Math.max(0f, base * LTV_ECON_UNIT_MULT_BASE * mult);
		if (baseLinear <= 0f) return 0f;

		final float ratio = STOCKPILE_BASELINE / baseLinear;
		final float scale = (float) Arithmetic.clamp(Math.pow(ratio, RATIO_EXP),
			STOCKPILE_SCALE_MIN, STOCKPILE_SCALE_MAX
		);

		return (int) Math.max(0f, baseLinear * scale);
	}

    public static final void addCreditsToLedgerFromTransactionWithTariffs(SubmarketPlugin submarket, PlayerMarketTransaction transaction) {
        if (submarket.getTariff() > 0f) {
			final float tariffValue = transaction.getCreditValue() * submarket.getTariff();

			MarketFinanceRegistry.instance().getLedger(submarket.getSubmarket().getMarket().getId()).add(
				PLAYER_MARKET_TRANSACTION_KEY, Math.abs(tariffValue), getDesc(PLAYER_MARKET_TRANSACTION_KEY)
			);
		}
    }

    public static final void addPortionOfTransactionToCommodityCell(
        PlayerMarketTransaction transaction, float ratio
    ) {
        for (CargoStackAPI stack : transaction.getSold().getStacksCopy()) {
			final var spec = settings.getCommoditySpec(stack.getCommodityId());
			if (spec == null || spec.isNonEcon()) continue;

			final CommodityCell cell = EconomyEngine.instance().getComCell(stack.getCommodityId(), transaction.getMarket().getId());
			cell.addStoredAmount(stack.getSize() * ratio);
		}
    }
}