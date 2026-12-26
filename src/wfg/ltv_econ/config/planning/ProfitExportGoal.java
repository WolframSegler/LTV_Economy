package wfg.ltv_econ.config.planning;

import static wfg.ltv_econ.constant.strings.LocalizedStrings.*;
import static wfg.native_ui.util.Globals.settings;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.math4.legacy.optim.linear.LinearConstraint;
import org.apache.commons.math4.legacy.optim.linear.Relationship;
import org.apache.commons.math4.legacy.optim.nonlinear.scalar.GoalType;

import com.fs.starfarer.api.campaign.econ.CommoditySpecAPI;

import wfg.ltv_econ.config.EconConfig;
import wfg.ltv_econ.config.IndustryConfigManager;
import wfg.ltv_econ.economy.planning.DenseModel;
import wfg.ltv_econ.economy.planning.ProductionMatrix;
import wfg.ltv_econ.economy.planning.WorkforceAllocator;
import wfg.ltv_econ.economy.planning.custom.CustomConstraint;
import wfg.ltv_econ.economy.planning.custom.CustomObjective;
import wfg.ltv_econ.economy.planning.custom.PlanningContext;
import wfg.ltv_econ.economy.planning.custom.VariableLayout;
import wfg.ltv_econ.economy.planning.custom.goalParams.DoubleParameter;
import wfg.ltv_econ.economy.planning.custom.goalParams.GoalParameter;
import wfg.ltv_econ.economy.planning.custom.goalParams.RadioParameter;
import wfg.native_ui.util.Arithmetic;

public class ProfitExportGoal implements CustomObjective, CustomConstraint {
    public static final String SERIAL_ID = "profit_export";
    private static final double DENSITY_MIN = 10d;
    private static final double DENSITY_MAX = 750d;

    public enum Metric { BASE_VALUE, ROVC }

    private Metric metric = Metric.BASE_VALUE;
    private double weight = 0.9d;
    private double targetFraction = 0.5d;
    private double penalty = 1d;
    private double densityStrength = 0.2d;

    @Override
    public ObjectiveAllocation allocateVariables(PlanningContext context) {
        final int C = context.commodityCount;
        final double[] coeffs = new double[C];
        final double[] slackMult = WorkforceAllocator.computeSlackMult(context.A);
        for (int c = 0; c < C; c++) coeffs[c] = penalty * slackMult[c];
        return new ObjectiveAllocation(coeffs);
    }

    @Override
    public void modifyWorkerObjective(double[] objective, VariableLayout layout, PlanningContext context) {
        final DenseModel dense = context.denseData;
        final int T = layout.tierCount;

        final double[] scores = new double[dense.columnSize];
        double maxScore = 0d;
        for (int col = 0; col < dense.columnSize; col++) {
            final int comIndex = dense.columnComIdx[col];
            if (comIndex < 0) continue;
            
            final double s = computeScore(col, dense);
            scores[col] = s;
            if (s > maxScore) maxScore = s;
        }
        if (maxScore == 0d) return;

        final double strength = Arithmetic.clamp(weight, 0d, 1d);
        for (int col = 0; col < dense.columnSize; col++) {
            final double normScore = scores[col] / maxScore; // [0, 1]
            final double multiplier = 1d - strength * normScore;
            if (multiplier >= 1d) continue;

            final int varBase = col * T;
            for (int t = 0; t < T; t++) {
                objective[varBase + t] *= multiplier;
            }
        }
    }

    public List<LinearConstraint> buildConstraints(VariableLayout layout, PlanningContext context, Map<String, ObjectiveAllocation> objectives) {
        final DenseModel dense = context.denseData;
        final double[][] A = context.A;
        final int T = layout.tierCount;
        final int C = context.commodityCount;

        final ObjectiveAllocation alloc = objectives.get(SERIAL_ID);
        final int slackStart = alloc.startIndex;

        final List<LinearConstraint> constraints = new ArrayList<>();

        for (int c = 0; c < C; c++) {
            final double[] coeffs = new double[layout.totalVars];

            for (int col = 0; col < dense.columnSize; col++) {
                final int o = dense.columnOutputIndex[col];
                final double base = A[c][o];
                if (base == 0d) continue;

                final double coeff = base * dense.columnOutputMod[col];
                final int varBase = col * T;
                for (int t = 0; t < T; t++) coeffs[varBase + t] += coeff;
            }

            coeffs[slackStart + c] = 1d;

            final double target = context.globalDemand[c] * targetFraction;
            constraints.add(new LinearConstraint(coeffs, Relationship.GEQ, target));
        }
        return constraints;
    }

    public List<String> getRequiredSegmentIds() { return List.of("faction"); }
    public List<String> getRequiredObjectiveIds() { return List.of(SERIAL_ID); }
    public String getSerializationId() { return SERIAL_ID; }
    public Set<GoalType> getSupportedGoalTypes() { return Set.of(GoalType.MINIMIZE); }
    public List<GoalParameter> getParameters() {
        return List.of(
            new RadioParameter(
                "metric", str("uiGoalParamValueMetric"),
                List.of(Metric.BASE_VALUE.name(), Metric.ROVC.name()),
                Map.of(
                    Metric.BASE_VALUE.name(), str("uiGoalParamValueMetricBaseValue"),
                    Metric.ROVC.name(), str("uiGoalParamValueMetricRoVC")
                ),
                () -> metric.name(),
                v -> metric = Metric.valueOf(v)
            ),
            new DoubleParameter(
                "weight", str("uiGoalParamDiscountStrength"),
                0d, 1d,
                () -> weight, v -> weight = v
            ),
            new DoubleParameter(
                "targetFraction", str("uiGoalParamTargetFraction"),
                0d, 1d,
                () -> targetFraction, v -> targetFraction = v
            ),
            new DoubleParameter(
                "penalty", str("uiGoalParamShortfallPenalty"),
                0d, 5d,
                () -> penalty, v -> penalty = v
            ),
            new DoubleParameter(
                "densityStrength", str("uiGoalParamDensityStrength"),
                0d, 1d,
                () -> densityStrength, v -> densityStrength = v
            )
        );
    }

    private final double computeScore(int col, DenseModel dense) {
        final int comIndex = dense.columnComIdx[col];
        final String comID = ProductionMatrix.getWorkerRelatedCommodityIDs().get(comIndex);
        final CommoditySpecAPI spec = settings.getCommoditySpec(comID);

        final double base = switch (metric) {
            case BASE_VALUE -> spec.getUnmodifiedBasePrice();
            case ROVC -> EconConfig.getRoVC(IndustryConfigManager.getIndConfig(dense.columnIndustryId[col]).occTag);
        };

        if (densityStrength <= 0d) return base;

        final double cargoSize = spec.getCargoSpace();
        if (cargoSize <= 0d) return base;

        final double density = spec.getUnmodifiedBasePrice() / cargoSize;
        final double normDens = Arithmetic.clamp((density - DENSITY_MIN) / (DENSITY_MAX - DENSITY_MIN), 0d, 1d);
        final double densMult = Arithmetic.lerp(0.5d, 2d, (float) normDens);
        return base * Arithmetic.lerp(1d, densMult, (float) densityStrength);
    }
}