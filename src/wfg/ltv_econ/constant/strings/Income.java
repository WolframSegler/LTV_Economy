package wfg.ltv_econ.constant.strings;

import static wfg.ltv_econ.constant.strings.LocalizedStrings.*;

import com.fs.starfarer.api.impl.campaign.ids.Strings;

import wfg.ltv_econ.config.EconConfig;

public final class Income {
    private Income() {};
    public static final String FACTION_CREW_WAGES_KEY = "faction_fleet_crew_wages";
    public static final String FACTION_CREW_WAGES_DESC = str("ledgerFactionCrewWagesDesc");

    public static final String FACTION_SHIP_PRODUCTION_KEY = "faction_ship_production";
    public static final String FACTION_SHIP_PRODUCTION_DESC = str("ledgerFactionShipProductionDesc");

    public static final String TRADE_FUEL_PREMIUM_KEY = "fuel_premium";
    public static final String TRADE_FUEL_PREMIUM_DESC = str("ledgerTradeFuelPremiumDesc");

    public static final String TRADE_FLEET_SHIPMENT_KEY = "trade_fleet_shipment";
    public static final String TRADE_FLEET_SHIPMENT_DESC = str("ledgerTradeFleetShipmentDesc");

    public static final String INDEPENDENT_BASE_FEE_KEY = "independent_base_fee";
    public static final String INDEPENDENT_BASE_FEE_DESC = str("ledgerIndependentBaseFeeDesc");

    public static final String INDEPENDENT_PER_TON_KEY = "independent_per_ton";
    public static final String INDEPENDENT_PER_TON_DESC = str("ledgerIndependentPerTonDesc");

    public static final String INDEPENDENT_VALUE_PERCENT_KEY = "independent_value_percent";
    public static final String INDEPENDENT_VALUE_PERCENT_DESC = str("ledgerIndependentValuePercentDesc");

    public static final String INDEPENDENT_HAZARD_PAY_KEY = "independent_hazard_pay";
    public static final String INDEPENDENT_HAZARD_PAY_DESC = str("ledgerIndependentHazardPayDesc");

    public static final String INDEPENDENT_FUEL_COST_KEY = "independent_fuel_cost";
    public static final String INDEPENDENT_FUEL_COST_DESC = str("ledgerIndependentFuelCostDesc");

    public static final String INDEPENDENT_PATROL_COST_KEY = "independent_patrol_cost";
    public static final String INDEPENDENT_PATROL_COST_DESC = str("ledgerIndependentPatrolCostDesc");

    public static final String WORKER_WAGES_KEY = "wages";
    public static final String WORKER_WAGES_DESC = str("ledgerWorkerWagesDesc");

    public static final String COLONY_HAZARD_PAY_KEY = "hazard_pay";
    public static final String COLONY_HAZARD_PAY_DESC = str("ledgerColonyHazardPayDesc");

    public static final String POLICY_COST_KEY = "policy_cost_";
    public static final String POLICY_COST_DESC = str("ledgerPolicyCostDesc");

    public static final String PLAYER_MARKET_TRANSACTION_KEY = "player_market";
    public static final String PLAYER_MARKET_TRANSACTION_DESC = str("ledgerPlayerMarketTransactionDesc");

    public static final String TRADE_EXPORT_KEY = "trade_export_";
    public static final String TRADE_EXPORT_DESC = str("ledgerTradeExportDesc");

    public static final String TRADE_IMPORT_KEY = "trade_import_";
    public static final String TRADE_IMPORT_DESC = str("ledgerTradeImportDesc");

    public static final String PRIVATE_SECTOR_KEY = "private_sector";
    public static final String PRIVATE_SECTOR_DESC = str("ledgerPrivateSectorEarningsDesc");

    public static final String INDUSTRY_INCOME_KEY = "industry_income_";
    public static final String INDUSTRY_INCOME_DESC = str("ledgerIndustryIncomeDesc");
    public static final String INDUSTRY_UPKEEP_KEY = "industry_upkeep";
    public static final String INDUSTRY_UPKEEP_DESC = str("ledgerIndustryUpkeepDesc");

    public static final String DEBT_DEBUFF_KEY = "ltv_econ_debt_debuff";
    public static final String DEBT_STABILITY_DEBUFF_DESC = str("ledgerDebtStabilityDebuffDesc");
    public static final String DEBT_UPKEEP_DEBUFF_DESC = str("ledgerDebtUpkeepDebuffDesc");
    public static final String DEBT_IMMIGRATION_DEBUFF_DESC = str("ledgerDebtImmigrationDebuffDesc");

    public static final String STOCKPILE_MARKUP_KEY = "stockpile_markup";
    public static final String STOCKPILE_MARKUP_DESC = str("ledgerStockpileMarkupDesc");

    public static String getDesc(String key) {
        switch (key) {
            case FACTION_CREW_WAGES_KEY: return FACTION_CREW_WAGES_DESC;
            case FACTION_SHIP_PRODUCTION_KEY: return FACTION_SHIP_PRODUCTION_DESC;
            case TRADE_FUEL_PREMIUM_KEY: return String.format(TRADE_FUEL_PREMIUM_DESC, Strings.X + EconConfig.FORCED_FUEL_IMPORT_COST_MULT);
            case TRADE_FLEET_SHIPMENT_KEY: return TRADE_FLEET_SHIPMENT_DESC;
            case INDEPENDENT_BASE_FEE_KEY: return INDEPENDENT_BASE_FEE_DESC;
            case INDEPENDENT_PER_TON_KEY: return INDEPENDENT_PER_TON_DESC;
            case INDEPENDENT_VALUE_PERCENT_KEY: return String.format(INDEPENDENT_VALUE_PERCENT_DESC, Strings.X + EconConfig.INDEPENDENT_TRADE_FLEET_PERCENT_CUT);
            case INDEPENDENT_HAZARD_PAY_KEY: return INDEPENDENT_HAZARD_PAY_DESC;
            case INDEPENDENT_FUEL_COST_KEY: return INDEPENDENT_FUEL_COST_DESC;
            case WORKER_WAGES_KEY: return WORKER_WAGES_DESC;
            case POLICY_COST_KEY: return POLICY_COST_DESC;
            case PLAYER_MARKET_TRANSACTION_KEY: return PLAYER_MARKET_TRANSACTION_DESC;
            case TRADE_EXPORT_KEY: return TRADE_EXPORT_DESC;
            case TRADE_IMPORT_KEY: return TRADE_IMPORT_DESC;
            case INDUSTRY_INCOME_KEY: return INDUSTRY_INCOME_DESC;
            case INDUSTRY_UPKEEP_KEY: return INDUSTRY_UPKEEP_DESC;
            case COLONY_HAZARD_PAY_KEY: return COLONY_HAZARD_PAY_DESC;
            case INDEPENDENT_PATROL_COST_KEY: return INDEPENDENT_PATROL_COST_DESC;
            case PRIVATE_SECTOR_KEY: return PRIVATE_SECTOR_DESC;
            case STOCKPILE_MARKUP_KEY: return STOCKPILE_MARKUP_DESC;
            default: return "";
        }
    }
}