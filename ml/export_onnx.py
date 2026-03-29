"""
Export trained LightGBM model to ONNX format for Java inference.
Validates that ONNX predictions match native LightGBM predictions.
"""

import json
import os
import numpy as np
import pandas as pd
import lightgbm as lgb
import onnxmltools
from onnxmltools.convert.common.data_types import FloatTensorType
import onnxruntime as ort

from train_model import FEATURE_COLUMNS, TARGET


def main():
    print("Loading trained model...")
    model = lgb.Booster(model_file="model/fraud_model.lgb")

    # Load test data for validation
    print("Loading test data for validation...")
    df = pd.read_csv("data/transactions.csv")
    X = df[FEATURE_COLUMNS].replace([np.inf, -np.inf], np.nan).fillna(0)
    X_sample = X.sample(n=min(1000, len(X)), random_state=42)

    # Native LightGBM predictions
    lgb_preds = model.predict(X_sample)

    # Convert to ONNX
    print("Converting to ONNX...")
    initial_types = [("features", FloatTensorType([None, len(FEATURE_COLUMNS)]))]
    onnx_model = onnxmltools.convert_lightgbm(
        model, initial_types=initial_types, target_opset=15
    )

    # Save ONNX model
    onnx_path = os.path.join(
        "..", "backend", "src", "main", "resources", "models", "fraud_model.onnx"
    )
    os.makedirs(os.path.dirname(onnx_path), exist_ok=True)
    onnxmltools.utils.save_model(onnx_model, onnx_path)
    print(f"ONNX model saved to {onnx_path}")

    # Also save locally for evaluation
    local_path = "model/fraud_model.onnx"
    onnxmltools.utils.save_model(onnx_model, local_path)

    # Validate ONNX predictions match LightGBM
    print("Validating ONNX predictions...")
    session = ort.InferenceSession(local_path)
    input_name = session.get_inputs()[0].name
    onnx_input = {input_name: X_sample.values.astype(np.float32)}
    onnx_output = session.run(None, onnx_input)

    # LightGBM ONNX classifier outputs: [labels, probabilities]
    onnx_probs = onnx_output[1]
    # Extract probability of class 1 (fraud)
    if isinstance(onnx_probs, list):
        onnx_fraud_probs = np.array([p[1] for p in onnx_probs])
    elif isinstance(onnx_probs, np.ndarray):
        if onnx_probs.ndim == 2:
            onnx_fraud_probs = onnx_probs[:, 1]
        else:
            onnx_fraud_probs = onnx_probs
    else:
        # Handle dict-like output
        onnx_fraud_probs = np.array([p.get(1, p.get("1", 0)) for p in onnx_probs])

    max_diff = np.max(np.abs(lgb_preds - onnx_fraud_probs))
    mean_diff = np.mean(np.abs(lgb_preds - onnx_fraud_probs))

    print(f"Max prediction difference: {max_diff:.8f}")
    print(f"Mean prediction difference: {mean_diff:.8f}")

    assert max_diff < 1e-5, f"ONNX predictions differ too much: max_diff={max_diff}"
    print("\n✓ ONNX model validated successfully!")
    print(f"  Model size: {os.path.getsize(local_path) / 1024:.1f} KB")


if __name__ == "__main__":
    main()
