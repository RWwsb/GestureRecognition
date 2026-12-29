import pandas as panda
from sklearn.ensemble import RandomForestClassifier
from sklearn.model_selection import train_test_split
from sklearn.metrics import accuracy_score, classification_report
from sklearn.neighbors import KNeighborsClassifier
from sklearn.preprocessing import StandardScaler
from sklearn.pipeline import Pipeline

csvFile = panda.read_csv("gesture_data\\gesture_data.csv") #Loading data



train_data = csvFile[csvFile["person"] != "person_Test"] #train on all but person Test
test_data = csvFile[csvFile["person"] == "person_Test"] #test on person Test

y = csvFile["gesture"] #labels

x_train = train_data.drop(["gesture", "person"], axis=1)
y_train = train_data["gesture"]

x_test = test_data.drop(["gesture", "person"], axis=1)
y_test = test_data["gesture"]

scaler = StandardScaler() #normalize values
neighbors = 5

KNN_classifier  = KNeighborsClassifier(n_neighbors=neighbors) #estimators = number of trees in the forest
knn_pipeline = Pipeline([
    ('scaler', scaler), ('knn', KNN_classifier)])
knn_pipeline.fit(x_train, y_train) #train on a scaled data

y_pred = knn_pipeline.predict(x_test)
print(accuracy_score(y_test, y_pred))

from sklearn.metrics import confusion_matrix
print(knn_pipeline.classes_) #see what gestures are being predicted and their order
print(confusion_matrix(y_test, y_pred)) #see how many of each gesture was predicted correctly 

import joblib 
joblib.dump(knn_pipeline, "KNN\\knn_model.pkl")

with open("KNN\\results.txt", "w") as file: #write results to a text file
    file.write("Parameters:\n")
    file.write(f"Neighbors: {neighbors}\n")
    file.write(f"Accuracy: {accuracy_score(y_test, y_pred)}\n")
    file.write("Classes:\n")
    file.write(str(knn_pipeline.classes_))
    file.write("\nConfusion Matrix:\n")
    file.write(str(confusion_matrix(y_test, y_pred)))
    file.write("\nClassification Report:\n")
    file.write(
        classification_report(
            y_test,
            y_pred
        )
    )
    file.write("\nTraining Data\n")
    file.write(str(train_data["gesture"].value_counts()))
    file.write("\n\nTesting Data\n")
    file.write(str(test_data["gesture"].value_counts()))


from skl2onnx import convert_sklearn
from skl2onnx.common.data_types import FloatTensorType

onnx_model = convert_sklearn(knn_pipeline, initial_types=[("input", FloatTensorType([None, 63]))]) 

with open("KNN\\knn_model.onnx", "wb") as f: #write the ONNX model to a file
    f.write(onnx_model.SerializeToString())

import json
with open("KNN\\classes.json", "w") as f: #write gesture classes to a json file
    json.dump(knn_pipeline.classes_.tolist(), f)