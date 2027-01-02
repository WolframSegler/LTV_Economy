package wfg.ltv_econ.submarket;

import com.fs.starfarer.api.campaign.CampaignUIAPI.CoreUITradeMode;
import com.fs.starfarer.api.campaign.CoreUIAPI;
import com.fs.starfarer.api.campaign.PlayerMarketTransaction;
import com.fs.starfarer.api.campaign.econ.CommodityOnMarketAPI;
import com.fs.starfarer.api.impl.campaign.ids.Commodities;
import com.fs.starfarer.api.impl.campaign.submarkets.OpenMarketPlugin;

import wfg.ltv_econ.config.EconConfig;
import wfg.ltv_econ.constant.strings.LocalizedStrings;
import wfg.ltv_econ.economy.commodity.CommodityCell;
import wfg.ltv_econ.economy.engine.EconomyEngine;

public class OpenSubmarketPlugin extends OpenMarketPlugin {

    @Override 
    public void updateCargoPrePlayerInteraction() {
        final EconomyEngine engine = EconomyEngine.instance();
        final CommodityCell shipsCell = engine.getOrCreateComCell(Commodities.SHIPS, market);
        final CommodityCell fuelCell = engine.getOrCreateComCell(Commodities.FUEL, market);
        final CommodityOnMarketAPI shipsCom = market.getCommodityData(Commodities.SHIPS);
        final CommodityOnMarketAPI fuelCom = market.getCommodityData(Commodities.FUEL);

        final int originalShipsMaxSupply = shipsCom.getMaxSupply();
        final int originalFuelMaxSupply = fuelCom.getMaxSupply();
        final int shipsInflow = (int) Math.round(Math.log10(Math.max(1f, getInflowQuantumNormalized(shipsCell))));
        final int fuelInflow = (int) Math.round(Math.log10(Math.max(1f, getInflowQuantumNormalized(fuelCell))));

        shipsCom.setMaxSupply(shipsInflow);
        fuelCom.setMaxSupply(fuelInflow);
        try {
            super.updateCargoPrePlayerInteraction();
        } finally {
            shipsCom.setMaxSupply(originalShipsMaxSupply);
            fuelCom.setMaxSupply(originalFuelMaxSupply);
        }
    }
		
	@Override
	public int getStockpileLimit(CommodityOnMarketAPI com) {
		return SubmarketHelpers.getStockpileLimit(com, market, submarket, false);
	}
	
    @Override
    public void reportPlayerMarketTransaction(PlayerMarketTransaction transaction) {
        super.reportPlayerMarketTransaction(transaction);
		if (market.isPlayerOwned()) return;

        SubmarketHelpers.addCreditsToLedgerFromTransactionWithTariffs(this, transaction);

        SubmarketHelpers.addPortionOfTransactionToCommodityCell(transaction, EconConfig.OPEN_MARKET_TO_STOCKPILES_RATIO);
    }

	@Override
	public String getTooltipAppendix(CoreUIAPI ui) {
		if (ui.getTradeMode() == CoreUITradeMode.SNEAK) {
			return LocalizedStrings.str("submarketProperDockingTransponderTxt");
		}
		return super.getTooltipAppendix(ui);
	}

	private static final float getInflowQuantumNormalized(final CommodityCell cell) {
		return cell.getProduction(true) + cell.mInformalImports + (cell.mInFactionImports + cell.mGlobalImports) / EconConfig.TRADE_INTERVAL;
	}

    @Override
    public PlayerEconomyImpactMode getPlayerEconomyImpactMode() {
        return PlayerEconomyImpactMode.BOTH;
    }
}