import pandas as pd
import matplotlib.pyplot as plt

from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics import accuracy_score, classification_report, confusion_matrix, log_loss
from sklearn.model_selection import train_test_split
from sklearn.naive_bayes import MultinomialNB
from sklearn.pipeline import Pipeline


DATASET_FILE = "external_ticket_dataset_1800.csv"
RESULTS_FILE = "external_classification_results_1800.csv"
ACCURACY_GRAPH_FILE = "external_accuracy_graph_1800.png"
LOSS_GRAPH_FILE = "external_loss_graph_1800.png"


def main():
    print("Script started")

    dataset = pd.read_csv(DATASET_FILE)
    print("Dataset loaded:", len(dataset), "rows")

    dataset["ticket_text"] = (
            dataset["subject"].fillna("") + " " + dataset["description"].fillna("")
    )

    x = dataset["ticket_text"]
    y = dataset["expected_category"]

    x_train, x_val, y_train, y_val, train_index, val_index = train_test_split(
        x,
        y,
        dataset.index,
        test_size=0.3,
        random_state=42,
        stratify=y
    )

    print("Training records:", len(x_train))
    print("Validation records:", len(x_val))

    model = Pipeline([
        ("tfidf", TfidfVectorizer(stop_words="english")),
        ("classifier", MultinomialNB())
    ])

    model.fit(x_train, y_train)

    train_predictions = model.predict(x_train)
    val_predictions = model.predict(x_val)

    train_accuracy = accuracy_score(y_train, train_predictions)
    val_accuracy = accuracy_score(y_val, val_predictions)

    train_probabilities = model.predict_proba(x_train)
    val_probabilities = model.predict_proba(x_val)

    train_loss = log_loss(y_train, train_probabilities, labels=model.classes_)
    val_loss = log_loss(y_val, val_probabilities, labels=model.classes_)

    print()
    print("Training accuracy:", round(train_accuracy * 100, 2), "%")
    print("Validation accuracy:", round(val_accuracy * 100, 2), "%")
    print("Training loss:", round(train_loss, 4))
    print("Validation loss:", round(val_loss, 4))

    print()
    print("Classification report:")
    print(classification_report(y_val, val_predictions))

    print("Confusion matrix:")
    print(confusion_matrix(y_val, val_predictions))

    results = dataset.loc[
        val_index,
        ["ticket_id", "subject", "description", "expected_category"]
    ].copy()

    results["predicted_category"] = val_predictions
    results["result"] = results.apply(
        lambda row: "Correct"
        if row["expected_category"] == row["predicted_category"]
        else "Incorrect",
        axis=1
    )

    results.to_csv(RESULTS_FILE, index=False)

    create_accuracy_graph(train_accuracy, val_accuracy)
    create_loss_graph(train_loss, val_loss)

    print()
    print("Results saved to:", RESULTS_FILE)
    print("Accuracy graph saved to:", ACCURACY_GRAPH_FILE)
    print("Loss graph saved to:", LOSS_GRAPH_FILE)
    print("Script finished")


def create_accuracy_graph(train_accuracy, val_accuracy):
    labels = ["Training", "Validation"]
    values = [train_accuracy * 100, val_accuracy * 100]

    plt.figure()
    plt.bar(labels, values)
    plt.title("Training and Validation Accuracy")
    plt.ylabel("Accuracy (%)")
    plt.ylim(0, 100)
    plt.savefig(ACCURACY_GRAPH_FILE, bbox_inches="tight")
    plt.close()


def create_loss_graph(train_loss, val_loss):
    labels = ["Training", "Validation"]
    values = [train_loss, val_loss]

    plt.figure()
    plt.bar(labels, values)
    plt.title("Training and Validation Loss")
    plt.ylabel("Log loss")
    plt.savefig(LOSS_GRAPH_FILE, bbox_inches="tight")
    plt.close()


if __name__ == "__main__":
    main()