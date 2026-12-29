# GestureRecognition
## Przeznaczenie
Aplikacja rozpoznaje gesty jednej dłoni na żywo z tylnej kamery urządzenia. Umożliwia ona zbieranie próbek (punktów dłoni) do pliku CSV. Obsługiwane gesty to: `fist`, `open_hand`, `peace`, `thumb_up`, `ok`.

## Cel i zakres
Celem aplikacji jest rozpoznawanie gestów dłoni w czasie rzeczywistym. Zakres obejmuje pozyskanie obrazu, detekcję punktów charakterystycznych dłoni, zbieranie danych, klasyfikację jednym z trzech modeli oraz prezentację wyniku.

## Wymagania
### Funkcjonalne
- wyświetlanie podglądu z kamery wraz ze szkieletem dłoni,
- rozpoznawanie pięciu gestów dłoni,
- wybór klasyfikatora w trakcie działania,
- nagrywanie próbek z przypisaniem osoby i gestu,
- zapis próbek do pliku CSV.
### Niefunkcjonalne
- płynne działanie na klatkach obrazu,
- działanie bez dostępu do sieci.

## Technologie
| Technologia | Zastosowanie |
| --- | --- |
| Kotlin | Język implementacji |
| Jetpack Compose | Interfejs użytkownika |
| CameraX | Podgląd i analiza klatek |
| MediaPipe Hand Landmarker | Wykrywanie punktów dłoni |
| ONNX Runtime | Uruchamianie klasyfikatorów |

## Architektura
Aplikacja została podzielona na warstwy (foldery) w zależności od pełnionej funkcji. Folder `view` zawiera interfejs, `data` obsługuje klatki i dane, `classifier` modele, a `utils` przetwarzanie, zapis i rysowanie punktów dłoni.

## Przepływ danych
Od każdego punktu dłoni odejmowane są współrzędne nadgarstka, dzięki czemu cechy nie zależą od położenia dłoni w kadrze.
```math
p'_i = p_i - p_0, \quad i = 0, 1, \ldots, 20
```

## Klasyfikatory
| Model | Zasada działania |
| --- | --- |
| SVM | Wyznacza granice klas z możliwie dużym marginesem |
| k-NN | Przypisuje klasę na podstawie najbliższych próbek | 
| Random Forest | Łączy wiele drzew decyzyjnych |

Modele są przygotowane poza aplikacją (`App_training_script`) i wczytywane w formacie ONNX. 

## Struktura aplikacji
| Plik | Rola |
| --- | --- |
| `MainActivity.kt` | Punkt startowy aplikacji |
| `view/Camera/CameraX.kt` | Uprawnienia, interfejs, obsługa wyników |
| `data/CameraAnalyzer/CameraAnalysis.kt` | Przetwarzanie klatek |
| `data/Landmarker.kt` | Konfiguracja MediaPipe |
| `classifier/modelClassifier.kt` | Obsługa modeli ONNX |
| `utils/CsvWriter.kt` | Normalizacja punktów i zapis CSV |
| `utils/HandOverlay.kt` | Rysowanie dłoni |

## Uruchomienie aplikacji
1. Sklonuj repozytorium i otwórz katalog `App_code` w aplikacji Android Studio.
2. Zweryfikuj, czy folder `app/src/main/assets` zawiera pliki:
   - `models/hand_landmarker.task`
   - `assetsModel/svm_model.onnx`
   - `assetsModel/knn_model.onnx`
   - `assetsModel/randomForest_model.onnx`
3. Uruchom aplikację na telefonie z Androidem 10 lub nowszym.
4. Zezwól na dostęp do kamery.

## Obsługa aplikacji
**Rozpoznawanie gestów:** Wybierz model i pokaż dłoń do kamery.

**Zbieranie danych:** Wybierz osobę w prawym górnym rogu ekranu oraz gest na dolnym pasku, a potem naciśnij przycisk nagrywania (ponowne wciśnięcie kończy zapisywanie).

Dane trafiają do pliku: 
```
Android/data/com.example.gesturerecognition/files/Download/gesture_data.csv
```
