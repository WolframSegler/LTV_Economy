package wfg.ltv_econ.economy.planning.custom;

public interface CustomObjective extends CustomGoal {
    ObjectiveAllocation allocateVariables(PlanningContext context);
    default void modifyWorkerObjective(double[] objective, VariableLayout layout, PlanningContext context) {}

    public static class ObjectiveAllocation {
        /** dense array of coefficients */
        public final double[] coefficients;
        public int startIndex;

        public ObjectiveAllocation(double[] coefficients) {
            this.coefficients = coefficients;
        }
    }
}