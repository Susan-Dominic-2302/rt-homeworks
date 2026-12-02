
## 1. Arhitectura
```mermaid
flowchart LR
    L["CTP Cluj live<br/>(serverul cursului)"]
    R(("RabbitMQ<br/>control.aut.utcluj.ro:11156"))
    J["Aplicație Java"]
    B(("Broker MQTT<br/>control.aut.utcluj.ro:11188"))
    E["ESP32-C3 Super Mini<br/>(voi)"]

    L -- "exchange cluj.vehicles" --> R
    R -- "poziții vehicule" --> J
    L -- "API REST: linii, stații" --> J
    B <-- "PRESSED---START" --> J
    J  -- "Distante" --> B
    E <-- "PRESSED---START" --> B
    B  -- "Distante" --> E
```

## 2. Mesajele MQTT
#### 2.1 Topicul de distante pe "ssatr/susan-dominic/server/distance"
- se trimite distanta de la statie pana la pozitia curenta a vehiculului periodic din doua in doua secunde

#### 2.2 Topicul de comenzi pe "ssatr/susan-dominic/server/comanda"
- este un topic bidirectional un de la selectarea liniei si statiei dorite se trimite de la Aplicatie Java spre esp32 atat distanta pe topicul distante cat si START pe topicul de comenzi
- din esp32 spre Aplicatie Java se trimite pe tot pe acest topic mesajul PRESSED la apasarea butonului de pe esp32 pentru a opri trimiterea distantei de pe topicul /distance 

## 3. Taskurile de pe placa

#### 3.1 run_DistanceReaderTask()
- citeste distanta apreriodic de pe MQTT din topicul /distance
- in functie de aceasta distanta comuta starea vitezei de clipire a LED-ului
- tine minte ultimul mesaj primit de pe MQTT

#### 3.2 run_LedBlinkTask()

- face periodic VARIABIL LED-ul sa clipeasca in functie de starea vitezei de clipire
- iar daca ultimul mesaj ese prea vechi se inceteaza clipirea

#### 3.3 run_ButtonTask()

- citeste aperiodic din coada pentru adasarea butonului repsingand apasarile prea dese
- pe urma comunica pe MQTT pe topicul /comanda PRESSED pentru a opri trimiterea distantei care declanseaza pe urma si oprirea clipirii LED-ului
  
#### 3.3 run_CommandTask()

- citeste aperiodic de pe MQTT pe topicul /comanda START care pornesete clipirea LED-ului si monemntul primirii acestuia

## 4. LED-ul și butonul
 LED-ul folosit este de pe pinul 8 integrat in placa
 Butonul folosit este ce integart in placa de de BOOT de pe pinul 9

## 5. Cum se rulează toata structura (Aplicatie Java + ESP32)
##### Rulare Aplicate Java:
   1. se afiseaza doua searchbar uri, unul pt linii si altul pt statii disponibile
   2. se introduc linia dorita iar la selectarea ei se poate urma spre alegerea dintre statiile corespunzatoare linie
   3. la selectarea unei linii si statii calculeaza se trimite periodic distanta dintre linia si statia aleasa la apasarea butonului Selecteaza
- daca nu sa selectat linia sau statia si se apasa butonul Selecteaza atunci se va desckide o fereastra avertizand acest lucru
- daca nu se alege linia inainte de statie se va afisa un mesaj de culoare rosie avertizand acest lucru.
##### ESP32:
   1. dupa ce se primeste START, pe MQTT se vor trimite si distantele intre linie si statie spre esp32 
   2. dupa va incepe LED-ul sa clipeasca in functie de distanta masrindusi frecventa clipiirilor cu cat distanta se miscoreaza
   3. la urcarea in autobuz se apasa pe buton si se trimite spre MQTT pe topicul de /comanda mesajul PRESSED 
   4. mesajul acesta opreste trimiterea distantelor iar dupa 5 secunde de la aceasta LED-ul se opreste


