package com.frauddetect.model;

import java.util.List;
import java.util.Map;

public record ScoringResult(
    double mlScore,
    double ruleScore,
    double combinedScore,
    String riskLevel,
    List<String> triggeredRules,
    String contextSummary,
    Map<String, Double> featureSummary
) {}
