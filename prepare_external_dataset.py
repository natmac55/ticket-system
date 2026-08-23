import re

import numpy as np
import pandas as pd


SOURCE_FILE = "aa_dataset-tickets-multi-lang-5-2-50-version.csv"
OUTPUT_FILE = "external_ticket_dataset_1800.csv"

RANDOM_STATE = 42
ROWS_PER_CATEGORY = 600


def mask_text(value):
    """
    Replace common identifying patterns with generic markers.
    """

    if pd.isna(value):
        return ""

    text = str(value)

    text = re.sub(
        r"<\s*name\s*>",
        "[NAME]",
        text,
        flags=re.IGNORECASE
    )

    text = re.sub(
        r"\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}\b",
        "[EMAIL]",
        text,
        flags=re.IGNORECASE
    )

    text = re.sub(
        r"https?://\S+|www\.\S+",
        "[URL]",
        text,
        flags=re.IGNORECASE
    )

    text = re.sub(
        r"\b(?:\d{1,3}\.){3}\d{1,3}\b",
        "[IP]",
        text
    )

    text = re.sub(
        r"(?<!\w)(?:\+?\d[\d\s().-]{7,}\d)(?!\w)",
        "[PHONE]",
        text
    )

    return text.strip()


def main():

    print("Loading external dataset...")

    dataset = pd.read_csv(SOURCE_FILE)

    print("Original records:", len(dataset))

    tag_columns = [
        "tag_1",
        "tag_2",
        "tag_3",
        "tag_4",
        "tag_5",
        "tag_6",
        "tag_7",
        "tag_8"
    ]

    required_columns = {
        "subject",
        "body",
        "language",
        "queue",
        "type",
        "priority",
        *tag_columns
    }

    missing_columns = required_columns - set(dataset.columns)

    if missing_columns:
        raise ValueError(
            "Source dataset is missing required columns: "
            + ", ".join(sorted(missing_columns))
        )

    dataset = dataset[
        dataset["language"] == "en"
        ].copy()

    print("English records:", len(dataset))

    account_tags = {
        "Account",
        "Authentication",
        "Authorization",
        "Login",
        "Password",
        "Password Reset",
        "Permission",
        "Access",
        "Access Control",
        "Access Management",
        "Access Restriction",
        "AccessManagement",
        "SystemAccess",
        "Data Access"
    }

    ticket_tags = (
        dataset[tag_columns]
        .fillna("")
        .astype(str)
        .apply(
            lambda row: set(row) - {""},
            axis=1
        )
    )

    is_account_support = ticket_tags.apply(
        lambda tags: bool(tags & account_tags)
    )

    is_general_enquiry = (
            dataset["queue"].eq("General Inquiry")
            |
            (
                    dataset["type"].eq("Request")
                    &
                    dataset["queue"].isin(
                        [
                            "Customer Service",
                            "Sales and Pre-Sales",
                            "Product Support"
                        ]
                    )
            )
    )

    is_technical_issue = (
            dataset["queue"].isin(
                [
                    "Technical Support",
                    "IT Support",
                    "Service Outages and Maintenance",
                    "Product Support"
                ]
            )
            &
            dataset["type"].isin(
                [
                    "Incident",
                    "Problem"
                ]
            )
    )

    dataset["expected_category"] = np.where(
        is_account_support,
        "Account Support",
        np.where(
            is_general_enquiry,
            "General Enquiry",
            np.where(
                is_technical_issue,
                "Technical Issue",
                None
            )
        )
    )

    dataset = dataset[
        dataset["expected_category"].notna()
    ].copy()

    print()
    print("Eligible records after mapping:")
    print(dataset["expected_category"].value_counts())

    selected_records = []

    categories = [
        "Technical Issue",
        "Account Support",
        "General Enquiry"
    ]

    for category in categories:

        category_records = dataset[
            dataset["expected_category"] == category
            ]

        if len(category_records) < ROWS_PER_CATEGORY:
            raise ValueError(
                f"Not enough {category} records. "
                f"Found {len(category_records)}, "
                f"but {ROWS_PER_CATEGORY} are required."
            )

        sample = category_records.sample(
            n=ROWS_PER_CATEGORY,
            random_state=RANDOM_STATE
        )

        selected_records.append(sample)

    refined_dataset = pd.concat(
        selected_records
    )

    refined_dataset = refined_dataset.sample(
        frac=1,
        random_state=RANDOM_STATE
    ).reset_index(drop=True)

    refined_dataset["subject"] = (
        refined_dataset["subject"]
        .apply(mask_text)
    )

    refined_dataset["description"] = (
        refined_dataset["body"]
        .apply(mask_text)
    )


    output = refined_dataset[
        [
            "subject",
            "description",
            "expected_category",
            "queue",
            "type",
            "priority"
        ]
    ].copy()

    output.rename(
        columns={
            "queue": "source_queue",
            "type": "source_type",
            "priority": "source_priority"
        },
        inplace=True
    )

    output.insert(
        0,
        "ticket_id",
        range(1, len(output) + 1)
    )

    output.to_csv(
        OUTPUT_FILE,
        index=False
    )

    print()
    print("Final dataset:")
    print(output["expected_category"].value_counts())

    print()
    print("Total records:", len(output))
    print("Saved to:", OUTPUT_FILE)


if __name__ == "__main__":
    main()