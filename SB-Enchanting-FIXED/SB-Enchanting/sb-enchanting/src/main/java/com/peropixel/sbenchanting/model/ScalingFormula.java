package com.peropixel.sbenchanting.model;
public enum ScalingFormula {
    LINEAR      ("linear",      "base * level"),
    EXPONENTIAL ("exponential", "base * level^1.5"),
    CONDITIONAL ("conditional", "base * level * condition_mult");
    private final String key, formula;
    ScalingFormula(String k,String f){key=k;formula=f;}
    public String getKey(){return key;} public String getFormula(){return formula;}
    public double calculate(double base, int level, double condMult) {
        return switch(this) {
            case LINEAR       -> base * level;
            case EXPONENTIAL  -> base * Math.pow(level, 1.5);
            case CONDITIONAL  -> base * level * condMult;
        };
    }
}
