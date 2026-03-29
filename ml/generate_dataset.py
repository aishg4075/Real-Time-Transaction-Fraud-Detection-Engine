"""
Generate synthetic transaction dataset for fraud detection model training.
Produces 500K transactions with ~2% fraud rate and clear, learnable fraud patterns.
"""

import numpy as np
import pandas as pd
import os
from datetime import datetime, timedelta

np.random.seed(42)

# --- Constants ---
NUM_TRANSACTIONS = 500_000
FRAUD_RATE = 0.02
NUM_USERS = 2000
START_DATE = datetime(2024, 1, 1)
END_DATE = datetime(2024, 6, 30)

MERCHANTS = [
    ("MCH001", "MegaMart Groceries", "grocery", "USA", "New York", 45.50),
    ("MCH002", "TechZone Electronics", "electronics", "USA", "San Francisco", 299.99),
    ("MCH003", "JetAir Travels", "travel", "USA", "Chicago", 450.00),
    ("MCH004", "QuickBite Restaurant", "food", "USA", "Los Angeles", 22.00),
    ("MCH005", "LuxFashion", "fashion", "GBR", "London", 185.00),
    ("MCH006", "GasNGo Fuel", "gas", "USA", "Houston", 55.00),
    ("MCH007", "HealthPlus Pharmacy", "pharmacy", "USA", "Phoenix", 35.00),
    ("MCH008", "StreamMax Entertainment", "entertainment", "USA", "Seattle", 15.99),
    ("MCH009", "CloudSub Services", "subscription", "USA", "Austin", 29.99),
    ("MCH010", "CryptoTrade Exchange", "crypto_exchange", "USA", "Miami", 1500.00),
    ("MCH011", "FreshMart Organic", "grocery", "USA", "Portland", 62.00),
    ("MCH012", "ElectroHub", "electronics", "USA", "Denver", 189.00),
    ("MCH013", "SkyHigh Airlines", "travel", "GBR", "London", 520.00),
    ("MCH014", "BurgerPalace", "food", "USA", "Dallas", 18.50),
    ("MCH015", "TrendSetters", "fashion", "USA", "New York", 120.00),
    ("MCH016", "PetroMax", "gas", "USA", "Atlanta", 48.00),
    ("MCH017", "MediCare Plus", "pharmacy", "USA", "Boston", 42.00),
    ("MCH018", "GameWorld", "entertainment", "USA", "San Jose", 59.99),
    ("MCH019", "MonthlyBox", "subscription", "GBR", "Manchester", 24.99),
    ("MCH020", "BitExchange Pro", "crypto_exchange", "SGP", "Singapore", 2500.00),
    ("MCH021", "ValueGrocer", "grocery", "USA", "Minneapolis", 38.00),
    ("MCH022", "GadgetStore", "electronics", "IND", "Mumbai", 150.00),
    ("MCH023", "TravelBuddy", "travel", "ARE", "Dubai", 680.00),
    ("MCH024", "PizzaExpress", "food", "GBR", "London", 25.00),
    ("MCH025", "DesignerOutlet", "fashion", "IND", "Delhi", 95.00),
    ("MCH026", "QuickFuel", "gas", "BRA", "Sao Paulo", 40.00),
    ("MCH027", "WellnessRx", "pharmacy", "USA", "Philadelphia", 55.00),
    ("MCH028", "CinemaPlus", "entertainment", "USA", "Las Vegas", 22.00),
    ("MCH029", "FitnessPro Sub", "subscription", "USA", "Charlotte", 39.99),
    ("MCH030", "WireTransfer Global", "wire_transfer", "NGA", "Lagos", 3000.00),
    ("MCH031", "SuperSave Market", "grocery", "BRA", "Rio de Janeiro", 30.00),
    ("MCH032", "SmartDevices", "electronics", "SGP", "Singapore", 350.00),
    ("MCH033", "GlobeTrotter", "travel", "NGA", "Abuja", 380.00),
    ("MCH034", "StreetEats", "food", "IND", "Bangalore", 12.00),
    ("MCH035", "ChicBoutique", "fashion", "BRA", "Sao Paulo", 78.00),
    ("MCH036", "FuelStop", "gas", "GBR", "Birmingham", 52.00),
    ("MCH037", "PharmaDirect", "pharmacy", "ARE", "Abu Dhabi", 45.00),
    ("MCH038", "LuckyBet Casino", "gambling", "GBR", "London", 200.00),
    ("MCH039", "PremiumStream", "subscription", "USA", "San Francisco", 19.99),
    ("MCH040", "CoinVault", "crypto_exchange", "NGA", "Lagos", 5000.00),
    ("MCH041", "DailyNeeds Mart", "grocery", "IND", "Chennai", 28.00),
    ("MCH042", "TechBargains", "electronics", "USA", "Raleigh", 220.00),
    ("MCH043", "AirConnect", "travel", "BRA", "Brasilia", 290.00),
    ("MCH044", "TastyBowl", "food", "USA", "Nashville", 16.00),
    ("MCH045", "UrbanStyle", "fashion", "USA", "Miami", 145.00),
    ("MCH046", "EcoFuel", "gas", "IND", "Hyderabad", 35.00),
    ("MCH047", "HealthFirst", "pharmacy", "GBR", "Edinburgh", 38.00),
    ("MCH048", "BetPro Sports", "gambling", "NGA", "Lagos", 500.00),
    ("MCH049", "DataCloud Sub", "subscription", "ARE", "Dubai", 49.99),
    ("MCH050", "QuickWire Send", "wire_transfer", "BRA", "Sao Paulo", 2000.00),
]

# Category risk mapping
CATEGORY_RISK = {
    "grocery": 0.05, "food": 0.05, "gas": 0.08, "pharmacy": 0.06,
    "subscription": 0.07, "entertainment": 0.10, "fashion": 0.15,
    "electronics": 0.25, "travel": 0.20, "crypto_exchange": 0.55,
    "gambling": 0.45, "wire_transfer": 0.50,
}

COUNTRY_RISK = {
    "USA": 0.10, "GBR": 0.12, "IND": 0.20, "SGP": 0.10,
    "ARE": 0.18, "BRA": 0.35, "NGA": 0.50,
}

CHANNELS = ["online", "pos", "atm", "mobile"]
CARD_TYPES = ["credit", "debit", "prepaid"]

# City coordinates for geo features
CITY_COORDS = {
    "New York": (40.7128, -74.0060), "San Francisco": (37.7749, -122.4194),
    "Chicago": (41.8781, -87.6298), "Los Angeles": (34.0522, -118.2437),
    "London": (51.5074, -0.1278), "Houston": (29.7604, -95.3698),
    "Phoenix": (33.4484, -112.0740), "Seattle": (47.6062, -122.3321),
    "Austin": (30.2672, -97.7431), "Miami": (25.7617, -80.1918),
    "Portland": (45.5152, -122.6784), "Denver": (39.7392, -104.9903),
    "Dallas": (32.7767, -96.7970), "Atlanta": (33.7490, -84.3880),
    "Boston": (42.3601, -71.0589), "San Jose": (37.3382, -121.8863),
    "Manchester": (53.4808, -2.2426), "Singapore": (1.3521, 103.8198),
    "Mumbai": (19.0760, 72.8777), "Dubai": (25.2048, 55.2708),
    "Delhi": (28.7041, 77.1025), "Sao Paulo": (-23.5505, -46.6333),
    "Lagos": (6.5244, 3.3792), "Philadelphia": (39.9526, -75.1652),
    "Las Vegas": (36.1699, -115.1398), "Charlotte": (35.2271, -80.8431),
    "Rio de Janeiro": (-22.9068, -43.1729), "Abuja": (9.0579, 7.4951),
    "Bangalore": (12.9716, 77.5946), "Minneapolis": (44.9778, -93.2650),
    "Birmingham": (52.4862, -1.8904), "Abu Dhabi": (24.4539, 54.3773),
    "Chennai": (13.0827, 80.2707), "Raleigh": (35.7796, -78.6382),
    "Brasilia": (-15.7975, -47.8919), "Nashville": (36.1627, -86.7816),
    "Hyderabad": (17.3850, 78.4867), "Edinburgh": (55.9533, -3.1883),
}


def haversine_km(lat1, lon1, lat2, lon2):
    R = 6371.0
    dlat = np.radians(lat2 - lat1)
    dlon = np.radians(lon2 - lon1)
    a = np.sin(dlat / 2) ** 2 + np.cos(np.radians(lat1)) * np.cos(np.radians(lat2)) * np.sin(dlon / 2) ** 2
    return R * 2 * np.arctan2(np.sqrt(a), np.sqrt(1 - a))


def generate_user_profiles(num_users):
    """Generate synthetic user profiles with behavioral baselines."""
    profiles = []
    for i in range(num_users):
        home_city = np.random.choice(list(CITY_COORDS.keys()), p=None)
        home_country = "USA"
        for m in MERCHANTS:
            if m[4] == home_city:
                home_country = m[3]
                break

        avg_amount = np.random.lognormal(mean=3.5, sigma=0.8)
        avg_amount = np.clip(avg_amount, 10, 500)

        profiles.append({
            "user_ref": f"USR{i:05d}",
            "home_city": home_city,
            "home_country": home_country,
            "home_lat": CITY_COORDS[home_city][0],
            "home_lng": CITY_COORDS[home_city][1],
            "avg_amount": avg_amount,
            "std_amount": avg_amount * np.random.uniform(0.3, 0.7),
            "preferred_channel": np.random.choice(CHANNELS, p=[0.35, 0.35, 0.10, 0.20]),
            "preferred_card": np.random.choice(CARD_TYPES, p=[0.50, 0.35, 0.15]),
            "txn_per_day": np.random.uniform(1, 8),
            "preferred_categories": np.random.choice(
                ["grocery", "food", "gas", "pharmacy", "subscription", "entertainment", "fashion", "electronics"],
                size=np.random.randint(2, 5), replace=False
            ).tolist(),
        })
    return profiles


def generate_legitimate_transaction(user, merchants, timestamp):
    """Generate a single legitimate transaction for a user."""
    # Pick merchant biased toward user's preferred categories
    weights = []
    for m in merchants:
        cat = m[2]
        if cat in user["preferred_categories"]:
            weights.append(3.0)
        elif cat in ["crypto_exchange", "gambling", "wire_transfer"]:
            weights.append(0.02)
        else:
            weights.append(0.5)
    weights = np.array(weights) / sum(weights)
    merchant = merchants[np.random.choice(len(merchants), p=weights)]

    merchant_id, merchant_name, category, country, city, merchant_avg = merchant
    lat, lng = CITY_COORDS.get(city, (0, 0))

    # Amount based on user profile and merchant average
    amount = np.random.lognormal(
        mean=np.log(max(user["avg_amount"], 1)),
        sigma=0.4
    )
    amount = round(np.clip(amount, 1.0, user["avg_amount"] * 4), 2)

    # Channel - mostly user's preferred
    if np.random.random() < 0.75:
        channel = user["preferred_channel"]
    else:
        channel = np.random.choice(CHANNELS)

    if np.random.random() < 0.80:
        card_type = user["preferred_card"]
    else:
        card_type = np.random.choice(CARD_TYPES)

    is_international = country != user["home_country"]

    # Add small random offset to coords
    lat += np.random.normal(0, 0.01)
    lng += np.random.normal(0, 0.01)

    return {
        "user_ref": user["user_ref"],
        "merchant_id": merchant_id,
        "merchant_name": merchant_name,
        "category": category,
        "amount": amount,
        "currency": "USD",
        "country": country,
        "city": city,
        "latitude": round(lat, 7),
        "longitude": round(lng, 7),
        "channel": channel,
        "card_type": card_type,
        "is_international": is_international,
        "timestamp": timestamp,
        "is_fraud": 0,
    }


def generate_fraud_transaction(user, merchants, timestamp, fraud_type):
    """Generate a fraudulent transaction with specific patterns."""
    if fraud_type == "high_amount_night":
        # High amount at night from new merchant
        high_risk_cats = ["electronics", "fashion", "crypto_exchange", "travel"]
        cand = [m for m in merchants if m[2] in high_risk_cats]
        merchant = cand[np.random.randint(len(cand))]
        amount = round(user["avg_amount"] * np.random.uniform(5, 20), 2)
        amount = max(amount, 500)
        hour = np.random.choice([0, 1, 2, 3, 4, 23])
        timestamp = timestamp.replace(hour=hour, minute=np.random.randint(60))
        channel = "online"
        card_type = np.random.choice(["credit", "prepaid"])

    elif fraud_type == "rapid_succession":
        # Multiple quick transactions from different merchants
        cand = [m for m in merchants if m[2] in ["electronics", "fashion", "entertainment"]]
        merchant = cand[np.random.randint(len(cand))]
        amount = round(np.random.uniform(50, 300), 2)
        channel = "online"
        card_type = "credit"

    elif fraud_type == "impossible_travel":
        # Transaction in a far-away country within short time
        far_countries = [m for m in merchants if m[3] in ["NGA", "BRA", "IND"] and m[3] != user["home_country"]]
        if not far_countries:
            far_countries = [m for m in merchants if m[3] != user["home_country"]]
        merchant = far_countries[np.random.randint(len(far_countries))]
        amount = round(np.random.uniform(200, 2000), 2)
        channel = np.random.choice(["pos", "atm"])
        card_type = user["preferred_card"]

    elif fraud_type == "cross_border_high_risk":
        # International transaction at high-risk merchant
        high_risk = [m for m in merchants if m[2] in ["crypto_exchange", "gambling", "wire_transfer"]]
        merchant = high_risk[np.random.randint(len(high_risk))]
        amount = round(np.random.uniform(1000, 10000), 2)
        channel = "online"
        card_type = np.random.choice(["credit", "prepaid"])

    elif fraud_type == "card_testing":
        # Multiple small transactions to test if card works
        merchant = merchants[np.random.randint(len(merchants))]
        amount = round(np.random.uniform(0.50, 5.00), 2)
        channel = "online"
        card_type = "credit"

    else:  # amount_anomaly
        # Significantly above user average
        merchant = merchants[np.random.randint(len(merchants))]
        amount = round(user["avg_amount"] * np.random.uniform(8, 25), 2)
        channel = np.random.choice(CHANNELS)
        card_type = user["preferred_card"]

    merchant_id, merchant_name, category, country, city, merchant_avg = merchant
    lat, lng = CITY_COORDS.get(city, (0, 0))
    lat += np.random.normal(0, 0.01)
    lng += np.random.normal(0, 0.01)
    is_international = country != user["home_country"]

    return {
        "user_ref": user["user_ref"],
        "merchant_id": merchant_id,
        "merchant_name": merchant_name,
        "category": category,
        "amount": amount,
        "currency": "USD",
        "country": country,
        "city": city,
        "latitude": round(lat, 7),
        "longitude": round(lng, 7),
        "channel": channel,
        "card_type": card_type,
        "is_international": is_international,
        "timestamp": timestamp,
        "is_fraud": 1,
    }


def compute_features(df):
    """Compute all 42 features for the dataset."""
    print("Computing features...")

    # Sort by user and timestamp for windowed features
    df = df.sort_values(["user_ref", "timestamp"]).reset_index(drop=True)

    # --- Temporal Features (1-12) ---
    df["hour_of_day"] = df["timestamp"].dt.hour
    df["day_of_week"] = df["timestamp"].dt.dayofweek
    df["is_weekend"] = (df["day_of_week"] >= 5).astype(int)
    df["is_night"] = ((df["hour_of_day"] >= 22) | (df["hour_of_day"] <= 5)).astype(int)

    # Time since last transaction per user
    df["prev_timestamp"] = df.groupby("user_ref")["timestamp"].shift(1)
    df["minutes_since_last_txn"] = (
        (df["timestamp"] - df["prev_timestamp"]).dt.total_seconds() / 60
    ).fillna(9999)

    # Window counts/sums per user
    df["txn_timestamp_unix"] = df["timestamp"].astype(np.int64) // 10**9

    for window_label, hours in [("1h", 1), ("24h", 24), ("7d", 168)]:
        col_count = f"txn_count_last_{window_label}"
        col_sum = f"amount_sum_last_{window_label}"
        df[col_count] = 0
        df[col_sum] = 0.0

    # Compute rolling window features per user
    user_groups = df.groupby("user_ref")
    count_1h, count_24h, count_7d = [], [], []
    sum_1h, sum_24h, sum_7d = [], [], []
    is_first_txn_list = []

    for _, group in user_groups:
        timestamps = group["timestamp"].values
        amounts = group["amount"].values
        n = len(group)
        c1, c24, c7 = np.zeros(n), np.zeros(n), np.zeros(n)
        s1, s24, s7 = np.zeros(n), np.zeros(n), np.zeros(n)
        first_txn = np.zeros(n)

        for i in range(n):
            if i == 0:
                first_txn[i] = 1
                continue
            t = timestamps[i]
            for j in range(i - 1, -1, -1):
                diff_hours = (t - timestamps[j]) / np.timedelta64(1, "h")
                if diff_hours > 168:
                    break
                if diff_hours <= 1:
                    c1[i] += 1
                    s1[i] += amounts[j]
                if diff_hours <= 24:
                    c24[i] += 1
                    s24[i] += amounts[j]
                c7[i] += 1
                s7[i] += amounts[j]

        count_1h.extend(c1)
        count_24h.extend(c24)
        count_7d.extend(c7)
        sum_1h.extend(s1)
        sum_24h.extend(s24)
        sum_7d.extend(s7)
        is_first_txn_list.extend(first_txn)

    df["txn_count_last_1h"] = count_1h
    df["txn_count_last_24h"] = count_24h
    df["txn_count_last_7d"] = count_7d
    df["amount_sum_last_1h"] = sum_1h
    df["amount_sum_last_24h"] = sum_24h
    df["amount_sum_last_7d"] = sum_7d
    df["is_first_txn"] = is_first_txn_list

    # --- Behavioral Features (13-26) ---
    user_stats = df.groupby("user_ref")["amount"].agg(["mean", "std", "median", "max"]).reset_index()
    user_stats.columns = ["user_ref", "user_mean", "user_std", "user_median", "user_max"]
    user_stats["user_std"] = user_stats["user_std"].fillna(1)
    df = df.merge(user_stats, on="user_ref", how="left")

    df["amount_zscore"] = (df["amount"] - df["user_mean"]) / df["user_std"].clip(lower=0.01)
    df["amount_vs_median"] = df["amount"] / df["user_median"].clip(lower=0.01)
    df["amount_vs_max"] = df["amount"] / df["user_max"].clip(lower=0.01)
    df["is_round_amount"] = df["amount"].apply(
        lambda x: 1 if x >= 100 and x % 100 == 0 else 0
    )
    df["is_high_value"] = (df["amount"] > 3 * df["user_mean"]).astype(int)

    # Unique merchants in windows
    unique_merch_24h = []
    unique_merch_7d = []
    new_merchant_list = []
    for _, group in df.groupby("user_ref"):
        merchants_seen = set()
        timestamps = group["timestamp"].values
        merchant_ids = group["merchant_id"].values
        n = len(group)
        um24, um7, nm = np.zeros(n), np.zeros(n), np.zeros(n)
        for i in range(n):
            t = timestamps[i]
            merch_24h_set = set()
            merch_7d_set = set()
            for j in range(i - 1, -1, -1):
                diff_hours = (t - timestamps[j]) / np.timedelta64(1, "h")
                if diff_hours > 168:
                    break
                if diff_hours <= 24:
                    merch_24h_set.add(merchant_ids[j])
                merch_7d_set.add(merchant_ids[j])
            um24[i] = len(merch_24h_set)
            um7[i] = len(merch_7d_set)
            nm[i] = 0 if merchant_ids[i] in merchants_seen else 1
            merchants_seen.add(merchant_ids[i])
        unique_merch_24h.extend(um24)
        unique_merch_7d.extend(um7)
        new_merchant_list.extend(nm)

    df["unique_merchants_24h"] = unique_merch_24h
    df["unique_merchants_7d"] = unique_merch_7d
    df["new_merchant"] = new_merchant_list

    # Channel frequency
    channel_map = {"online": 0, "pos": 1, "atm": 2, "mobile": 3}
    df["channel_encoded"] = df["channel"].map(channel_map)
    user_channel_freq = df.groupby(["user_ref", "channel"]).size().reset_index(name="ch_count")
    user_total = df.groupby("user_ref").size().reset_index(name="total_count")
    user_channel_freq = user_channel_freq.merge(user_total, on="user_ref")
    user_channel_freq["channel_frequency"] = user_channel_freq["ch_count"] / user_channel_freq["total_count"]
    df = df.merge(
        user_channel_freq[["user_ref", "channel", "channel_frequency"]],
        on=["user_ref", "channel"], how="left"
    )
    df["channel_frequency"] = df["channel_frequency"].fillna(0.25)
    df["unusual_channel"] = (df["channel_frequency"] < 0.15).astype(int)

    # Card type match
    user_card_mode = df.groupby("user_ref")["card_type"].agg(lambda x: x.mode()[0] if len(x.mode()) > 0 else "credit").reset_index()
    user_card_mode.columns = ["user_ref", "typical_card"]
    df = df.merge(user_card_mode, on="user_ref", how="left")
    df["card_type_match"] = (df["card_type"] == df["typical_card"]).astype(int)

    # Category frequency
    user_cat_freq = df.groupby(["user_ref", "category"]).size().reset_index(name="cat_count")
    user_cat_freq = user_cat_freq.merge(user_total, on="user_ref")
    user_cat_freq["category_frequency"] = user_cat_freq["cat_count"] / user_cat_freq["total_count"]
    df = df.merge(
        user_cat_freq[["user_ref", "category", "category_frequency"]],
        on=["user_ref", "category"], how="left"
    )
    df["category_frequency"] = df["category_frequency"].fillna(0.05)
    df["unusual_category"] = (df["category_frequency"] < 0.05).astype(int)

    # Velocity spike
    user_hourly_avg = df.groupby("user_ref")["txn_count_last_1h"].mean().reset_index()
    user_hourly_avg.columns = ["user_ref", "avg_hourly_txn"]
    df = df.merge(user_hourly_avg, on="user_ref", how="left")
    df["velocity_spike"] = (df["txn_count_last_1h"] > 3 * df["avg_hourly_txn"].clip(lower=0.5)).astype(int)

    # --- Merchant Features (27-34) ---
    merchant_stats = df.groupby("merchant_id").agg(
        merchant_fraud_rate=("is_fraud", "mean"),
        merchant_avg_txn=("amount", "mean"),
        merchant_txn_volume=("amount", "count"),
    ).reset_index()
    df = df.merge(merchant_stats, on="merchant_id", how="left")

    df["amount_vs_merchant_avg"] = df["amount"] / df["merchant_avg_txn"].clip(lower=0.01)
    df["merchant_category_risk"] = df["category"].map(CATEGORY_RISK).fillna(0.1)
    df["merchant_country_risk"] = df["country"].map(COUNTRY_RISK).fillna(0.15)
    df["is_high_risk_merchant"] = (df["merchant_fraud_rate"] > 0.02).astype(int)

    # Merchant age (days since first txn at this merchant)
    merchant_first = df.groupby("merchant_id")["timestamp"].min().reset_index()
    merchant_first.columns = ["merchant_id", "merchant_first_txn"]
    df = df.merge(merchant_first, on="merchant_id", how="left")
    df["merchant_age_days"] = (df["timestamp"] - df["merchant_first_txn"]).dt.total_seconds() / 86400

    # --- Geo Features (35-42) ---
    df["prev_lat"] = df.groupby("user_ref")["latitude"].shift(1)
    df["prev_lng"] = df.groupby("user_ref")["longitude"].shift(1)

    # Distance from last transaction
    has_prev = df["prev_lat"].notna()
    df["distance_from_last_txn_km"] = 0.0
    if has_prev.any():
        df.loc[has_prev, "distance_from_last_txn_km"] = df.loc[has_prev].apply(
            lambda r: haversine_km(r["prev_lat"], r["prev_lng"], r["latitude"], r["longitude"]),
            axis=1,
        )

    # Impossible travel
    df["impossible_travel"] = 0
    mask = (df["minutes_since_last_txn"] > 0) & (df["minutes_since_last_txn"] < 9999)
    speed = df.loc[mask, "distance_from_last_txn_km"] / (df.loc[mask, "minutes_since_last_txn"] / 60)
    df.loc[mask, "impossible_travel"] = (speed > 900).astype(int)

    df["is_international"] = df["is_international"].astype(int)

    df["country_risk_score"] = df["country"].map(COUNTRY_RISK).fillna(0.15)

    # New country / new city for user
    new_country_list, new_city_list = [], []
    for _, group in df.groupby("user_ref"):
        countries_seen = set()
        cities_seen = set()
        nc, nci = [], []
        for _, row in group.iterrows():
            nc.append(0 if row["country"] in countries_seen else 1)
            nci.append(0 if row["city"] in cities_seen else 1)
            countries_seen.add(row["country"])
            cities_seen.add(row["city"])
        new_country_list.extend(nc)
        new_city_list.extend(nci)

    df["new_country"] = new_country_list
    df["new_city"] = new_city_list

    # Distance from home
    user_home = df.groupby("user_ref")[["latitude", "longitude"]].first().reset_index()
    user_home.columns = ["user_ref", "home_lat", "home_lng"]
    df = df.merge(user_home, on="user_ref", how="left", suffixes=("", "_home"))

    df["distance_from_home_km"] = df.apply(
        lambda r: haversine_km(r["home_lat"], r["home_lng"], r["latitude"], r["longitude"])
        if pd.notna(r["home_lat"]) else 0, axis=1
    )

    # Geo velocity
    df["geo_velocity_kmh"] = 0.0
    mask2 = (df["minutes_since_last_txn"] > 0) & (df["minutes_since_last_txn"] < 9999)
    df.loc[mask2, "geo_velocity_kmh"] = (
        df.loc[mask2, "distance_from_last_txn_km"]
        / (df.loc[mask2, "minutes_since_last_txn"] / 60).clip(lower=0.001)
    )

    # Cleanup temp columns
    drop_cols = [
        "prev_timestamp", "txn_timestamp_unix", "user_mean", "user_std",
        "user_median", "user_max", "ch_count", "total_count", "typical_card",
        "cat_count", "avg_hourly_txn", "merchant_first_txn",
        "prev_lat", "prev_lng", "home_lat", "home_lng",
        "channel_encoded",
    ]
    df = df.drop(columns=[c for c in drop_cols if c in df.columns], errors="ignore")

    return df


def main():
    print("Generating user profiles...")
    users = generate_user_profiles(NUM_USERS)

    print(f"Generating {NUM_TRANSACTIONS} transactions...")
    transactions = []
    total_seconds = int((END_DATE - START_DATE).total_seconds())

    num_fraud = int(NUM_TRANSACTIONS * FRAUD_RATE)
    num_legit = NUM_TRANSACTIONS - num_fraud

    # Generate legitimate transactions
    for i in range(num_legit):
        user = users[np.random.randint(len(users))]
        ts = START_DATE + timedelta(seconds=np.random.randint(0, total_seconds))
        txn = generate_legitimate_transaction(user, MERCHANTS, ts)
        txn["transaction_id"] = f"TXN{i:07d}"
        transactions.append(txn)

        if (i + 1) % 100000 == 0:
            print(f"  Generated {i + 1} legitimate transactions...")

    # Generate fraudulent transactions
    fraud_types = [
        "high_amount_night", "rapid_succession", "impossible_travel",
        "cross_border_high_risk", "card_testing", "amount_anomaly",
    ]
    for i in range(num_fraud):
        user = users[np.random.randint(len(users))]
        ts = START_DATE + timedelta(seconds=np.random.randint(0, total_seconds))
        fraud_type = fraud_types[i % len(fraud_types)]
        txn = generate_fraud_transaction(user, MERCHANTS, ts, fraud_type)
        txn["transaction_id"] = f"TXN{num_legit + i:07d}"
        transactions.append(txn)

    df = pd.DataFrame(transactions)
    df["timestamp"] = pd.to_datetime(df["timestamp"])

    print("Computing features...")
    df = compute_features(df)

    # Save
    os.makedirs("data", exist_ok=True)
    output_path = os.path.join("data", "transactions.csv")
    df.to_csv(output_path, index=False)

    print(f"\nDataset saved to {output_path}")
    print(f"Total transactions: {len(df)}")
    print(f"Fraud rate: {df['is_fraud'].mean():.4f}")
    print(f"Fraud count: {df['is_fraud'].sum()}")
    print(f"Columns: {len(df.columns)}")
    print(f"Feature columns: {[c for c in df.columns if c not in ['transaction_id', 'user_ref', 'merchant_id', 'merchant_name', 'currency', 'timestamp', 'is_fraud', 'category', 'country', 'city', 'channel', 'card_type']]}")


if __name__ == "__main__":
    main()
