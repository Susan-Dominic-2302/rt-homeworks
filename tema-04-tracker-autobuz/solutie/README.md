#### Rol Aplicate Java:
1. ###### Task proceseaza datele de la RabbitQm [periodic pentru **linii**](secret 1)
   1. preia toate **linile** curente precum pozitiile lor
   2. dupa care le inregistreaza sau le face update intro structura de date asigurand excluderea mutuala (<span style="color: green;">**ConcurrentHashMap**</span>)
2. ###### Task proceseaza datele de la RabbitQm [periodic pentru **stati**](secret 2[:)
    1. preia toate **statile** curente precum pozitiile lor
    2. dupa care le inregistreaza sau le face update intro structura de date asigurand excluderea mutuala (<span style="color: green;">**ConcurrentHashMap**</span>)
3. ###### Proceseaza interfata:
   1. se afiseaza doua searchbar uri, unul pt linii si altul pt statii disponibile
   2. la selectarea unei linii si statii calculeaza distanta dintre ele in `private volatile double distanta = Double.MAX_VALUE`
   3. activeaza o cerere (da switch la un `private volatile boolean cerere = false`) pentru taskul aperiodic de trimitere spre MQTT
4. ###### Task trimitere spre MQTT broker:
   1. verifica periodic `cerere`
   2. daca `cerere == true` atunci trimiti spre MQTT periodic distanta
   3. altfel `cerere == false` rulezi in gol
5. ###### Executa [sporadic]() daca apare o comanda de incetare a trimiterii distantei pe MQTT prin setarea `cerere = false` si reseteaza `distanta = Double.MAX_VALUE`


