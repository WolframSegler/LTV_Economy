package wfg.ltv_econ.config.planning;

import static wfg.ltv_econ.constant.strings.LocalizedStrings.str;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.math4.legacy.optim.linear.LinearConstraint;
import org.apache.commons.math4.legacy.optim.linear.Relationship;
import org.apache.commons.math4.legacy.optim.nonlinear.scalar.GoalType;

import wfg.ltv_econ.economy.planning.DenseModel;
import wfg.ltv_econ.economy.planning.WorkforceAllocator;
import wfg.ltv_econ.economy.planning.custom.CustomConstraint;
import wfg.ltv_econ.economy.planning.custom.CustomObjective;
import wfg.ltv_econ.economy.planning.custom.PlanningContext;
import wfg.ltv_econ.economy.planning.custom.VariableLayout;
import wfg.ltv_econ.economy.planning.custom.goalParams.DoubleParameter;
import wfg.ltv_econ.economy.planning.custom.goalParams.GoalParameter;

/**
 * Soft goal: produce the player faction's demand for all commodities.
 * Under-production is penalised by slack. {@link #penalty} = 0 disables enforcement; {@code 1} matches
 * the base allocator's slack cost.
 */
public class FactionDemandCoverageGoal implements CustomObjective, CustomConstraint {
    public static final String SERIAL_ID = "faction_demand_coverage";

    private double penalty = 1d;
    private double buffer = 0.05d;

    @Override
    public ObjectiveAllocation allocateVariables(PlanningContext context) {
        final double[] slack = WorkforceAllocator.computeSlackMult(context.A);
        final int C = context.commodityCount;
        final double[] coeffs = new double[C];
        for (int c = 0; c < C; c++) {
            coeffs[c] = penalty * slack[c];
        }
        return new ObjectiveAllocation(coeffs);
    }

    public List<LinearConstraint> buildConstraints(VariableLayout layout, PlanningContext context, Map<String, ObjectiveAllocation> objectives) {
        final DenseModel dense = context.denseData;
        final double[][] A = context.A;
        final int T = layout.tierCount;
        final int C = context.commodityCount;
        final int slackStart = objectives.get(SERIAL_ID).startIndex;

        final int localIdx = context.segments.indexOf("local");
        final int factionIdx = context.segments.indexOf("faction");
        final double demandMult = 1d + buffer;

        final ArrayList<LinearConstraint> constraints = new ArrayList<>();

        for (int m = 0; m < dense.marketStart.length - 1; m++) {
            final int start = dense.marketStart[m];
            final int end = dense.marketStart[m + 1];
            if (start == end) continue;

            for (int c = 0; c < C; c++) {
                final double[] coeffs = new double[layout.totalVars];

                for (int col = start; col < end; col++) {
                    final int o = dense.columnOutputIndex[col];
                    final double base = A[c][o];
                    if (base == 0d) continue;

                    final double coeff = base * dense.columnOutputMod[col];
                    coeffs[col * T + localIdx] += coeff;
                }

                constraints.add(new LinearConstraint(coeffs, Relationship.LEQ, context.marketDemand[m][c] * demandMult));
            }
        }

        for (int c = 0; c < C; c++) {
            final double[] coeffs = new double[layout.totalVars];

            for (int col = 0; col < dense.columnSize; col++) {
                final int o = dense.columnOutputIndex[col];
                final double base = A[c][o];
                if (base == 0d) continue;

                final double coeff = base * dense.columnOutputMod[col];
                final int varBase = col * T;
                coeffs[varBase + localIdx] += coeff;
                coeffs[varBase + factionIdx] += coeff;
            }

            coeffs[slackStart + c] = 1d;
            constraints.add(new LinearConstraint(coeffs, Relationship.GEQ, context.factionDemand[c] * demandMult));
        }

        return constraints;
    }

    public String getSerializationId() { return SERIAL_ID; }
    public Set<GoalType> getSupportedGoalTypes() { return Set.of(GoalType.MINIMIZE); }
    public List<String> getRequiredSegmentIds() {
        return List.of("local", "faction");
    }
    public List<String> getRequiredObjectiveIds() {
        return Collections.singletonList(SERIAL_ID);
    }

    @Override
    public List<GoalParameter> getParameters() {
        return List.of(
            new DoubleParameter(
                "penalty",
                str("uiGoalParamUnderProductionPenalty"),
                0d, 5d,
                () -> FactionDemandCoverageGoal.this.penalty,
                (v) -> FactionDemandCoverageGoal.this.penalty = v
            ),
            new DoubleParameter(
                "buffer",
                str("uiGoalParamProductionBuffer"),
                1d, 2d,
                () -> FactionDemandCoverageGoal.this.buffer,
                (v) -> FactionDemandCoverageGoal.this.buffer = v
            )
        );
    }
}