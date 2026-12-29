import pandas as panda
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.svm import SVC
from sklearn.preprocessing import StandardScaler
from sklearn.metrics import accuracy_score, classification_report

csvFile = panda.read_csv("gesture_data\\gesture_data.csv") #Loading data

train_data = csvFile[csvFile["person"] != "person_Test"] #train on all but person Test
test_data = csvFile[csvFile["person"] == "person_Test"] #test on person Test

x_train = train_data.drop(["gesture", "person"], axis=1)
y_train = train_data["gesture"]

x_test = test_data.drop(["gesture", "person"], axis=1)
y_test = test_data["gesture"]


scaler = StandardScaler() #normalize values

svm_classifier = SVC(kernel="rbf", C=1.0, random_state=42, probability=True) #C = regularization paramater to control margin vs misclassification
svm_pipeline = Pipeline([
    ('scaler', scaler), ('svm', svm_classifier)])
svm_pipeline.fit(x_train, y_train) #train on a scaled data
y_pred = svm_pipeline.predict(x_test)

print(accuracy_score(y_test, y_pred))

from sklearn.metrics import confusion_matrix
print(svm_pipeline.classes_) #see what gestures are being predicted and their order
print(confusion_matrix(y_test, y_pred)) #see how many of each gesture was predicted correctly 

with open("SVM\\results.txt", "w") as file: #write results to a text file
    file.write("Parameters:\n")
    file.write("Kernel: rbf\n")
    file.write("C: 1.0\n\n") 
    file.write(f"Accuracy: {accuracy_score(y_test, y_pred)}\n")
    file.write("Classes:\n")
    file.write(str(svm_pipeline.classes_))
    file.write("\nConfusion Matrix:\n")
    file.write(str(confusion_matrix(y_test, y_pred)))
    file.write("\nClassification Report:\n")
    file.write(
        classification_report(
            y_test,
            y_pred,
        )
    )
    file.write("\nTraining Data\n")
    file.write(str(train_data["gesture"].value_counts()))
    file.write("\n\nTesting Data\n")
    file.write(str(test_data["gesture"].value_counts()))

from skl2onnx import convert_sklearn
from skl2onnx.common.data_types import FloatTensorType

onnx_model = convert_sklearn(svm_pipeline, initial_types=[("input", FloatTensorType([None, 63]))]) 

with open("SVM\\svm_model.onnx", "wb") as f: #write the ONNX model to a file
    f.write(onnx_model.SerializeToString())

import json
with open("SVM\\classes.json", "w") as f: #write gesture classes to a json file
    json.dump(svm_pipeline.classes_.tolist(), f)

