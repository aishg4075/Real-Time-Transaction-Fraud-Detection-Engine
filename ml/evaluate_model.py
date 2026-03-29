"""
Evaluate the trained fraud detection model and assert metric targets.
This script is run in CI to verify model quality.
"""

import json
import os
import sys
import numpy as np
import pandas as pd
import lightgbm as lgb
from sklearn.model_selection import train_test_split
from sklearn.metrics import (
    precision_score, recall_score, f1_score,
    classification_report, confusion_matrix, roc_auc_score,
)

from train_model import FEATURE_COLUMNS, TARGET


def main():
    # Check if model and data exist
    if not os.path.exists("model/fraud_model.lgb"):
        print("Model not found. Run train_model.py first.")
        # In CI, the model should already be committed or generated
        sys.exit(1)

    if not os.path.exists("data/transactions.csv"):
        print("Dataset not found. Run generate_dataset.py first.")
        sys.exit(1)

    print("Loading model and data...")
    model = lgb.Booster(model_file="model/fraud_model.lgb")

    df = pd.read_csv("data/transactions.csv")
    X = df[FEATURE_COLUMNS].replace([np.inf, -np.inf], np.nan).fillna(0)
    y = df[TARGET]

    # Same split as training
    _, X_test, _, y_test = train_test_split(
        X, y, test_size=0.2, random_state=42, stratify=y
    )

    # Load threshold
    with open("model/threshold.json", "r") as f:
        threshold = json.load(f)["threshold"]

    print(f"Using threshold: {threshold:.4f}")

    # Predictions
    y_prob = model.predict(X_test)
    y_pred = (y_prob >= threshold).astype(int)

    # Metrics
    precision = precision_score(y_test, y_pred)
    recall = recall_score(y_test, y_pred)
    f1 = f1_score(y_test, y_pred)
    auc_roc = roc_auc_score(y_test, y_prob)
    cm = confusion_matrix(y_test, y_pred)

    print(f"\n{'='*60}")
    print(f"  FRAUD DETECTION MODEL EVALUATION")
    print(f"{'='*60}")
    print(f"  Precision:  {precision:.4f}  (target: >= 0.962)")
    print(f"  Recall:     {recall:.4f}  (target: >= 0.918)")
    print(f"  F1 Score:   {f1:.4f}")
    print(f"  AUC-ROC:    {auc_roc:.4f}")
    print(f"  Threshold:  {threshold:.4f}")
    print(f"{'='*60}")

    print(f"\nConfusion Matrix:")
    print(f"  TN={cm[0][0]:>6}  FP={cm[0][1]:>6}")
    print(f"  FN={cm[1][0]:>6}  TP={cm[1][1]:>6}")

    print(f"\nClassification Report:")
    print(classification_report(y_test, y_pred, target_names=["Legitimate", "Fraud"]))

    # Save metrics
    metrics = {
        "precision": float(precision),
        "recall": float(recall),
        "f1_score": float(f1),
        "auc_roc": float(auc_roc),
        "threshold": float(threshold),
        "confusion_matrix": {
            "true_negatives": int(cm[0][0]),
            "false_positives": int(cm[0][1]),
            "false_negatives": int(cm[1][0]),
            "true_positives": int(cm[1][1]),
        },
        "test_samples": int(len(y_test)),
        "fraud_samples": int(y_test.sum()),
    }

    os.makedirs("data", exist_ok=True)
    with open("data/metrics.json", "w") as f:
        json.dump(metrics, f, indent=2)
    print("Metrics saved to data/metrics.json")

    # Assert targets
    assert precision >= 0.962, f"FAILED: Precision {precision:.4f} < 0.962"
    assert recall >= 0.918, f"FAILED: Recall {recall:.4f} < 0.918"
    print("\n✓ All metric targets met!")


if __name__ == "__main__":
    main()
