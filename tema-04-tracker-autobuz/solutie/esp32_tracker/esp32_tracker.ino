#include "config.h"
#include "connection.h"

// Distanța (m) -> jumătate de perioadă de clipire (ms)
const uint32_t BLINK_FAST_MS = 100;    // aproape de stație
const uint32_t BLINK_SLOW_MS = 1000;   // departe de stație
const float DIST_NEAR_M = 20.0f;       // sub această distanță: clipire maximă
const float DIST_FAR_M = 500.0f;       // peste această distanță: clipire minimă

//--------------------------------------------------------------------------------------------------------
const uint32_t DATA_TIMEOUT_MS = 5000;

QueueHandle_t commandQueue;
volatile bool pornit = false;               // pus pe true de START
volatile uint32_t ultimaActivitate = 0;     // millis() la ultimul START sau ultima distanță
//--------------------------------------------------------------------------------------------------------

QueueHandle_t distanceQueue;
QueueHandle_t buttonQueue;

volatile uint32_t blinkMs = BLINK_SLOW_MS;   // scris de taskul aperiodic, citit de cel periodic

uint32_t distanceToBlinkMs(float d)
{
    if (d <= DIST_NEAR_M) return BLINK_FAST_MS;
    if (d >= DIST_FAR_M) return BLINK_SLOW_MS;
    float f = (d - DIST_NEAR_M) / (DIST_FAR_M - DIST_NEAR_M);
    return BLINK_FAST_MS + (uint32_t)(f * (BLINK_SLOW_MS - BLINK_FAST_MS));
}

// TASK APERIODIC 1: distanța -> viteza de clipire
void run_DistanceReaderTask(void *arg)
{
    char text[COMMAND_MAX_LEN];
    for (;;)
    {
        xQueueReceive(distanceQueue, text, portMAX_DELAY);

        char *end;
        float d = strtof(text, &end);
        if (end == text)
        {
            Serial.printf("[distanta] valoare invalida: %s\n", text);
            continue;
        }
        blinkMs = distanceToBlinkMs(d);
        ultimaActivitate = millis();
        Serial.printf("[distanta] %.0f m -> clipire la %lu ms\n", d, (unsigned long)blinkMs);
    }
}

// TASK APERIODIC 2: comenzile de pe topicul "comanda"
void run_CommandTask(void *arg)
{
    char cmd[COMMAND_MAX_LEN];
    for (;;)
    {
        xQueueReceive(commandQueue, cmd, portMAX_DELAY);

        if (strcmp(cmd, "START") == 0)
        {
            ultimaActivitate = millis();    // întâi timpul, apoi flagul
            pornit = true;
            Serial.println("[comanda] START -> clipire pornita");
        }
        // orice altceva (inclusiv propriul "PRESSED" primit înapoi) se ignoră
    }
}

// TASK PERIODIC: clipește cât timp e pornit și vin date
void run_LedBlinkTask(void *arg)
{
    TickType_t last = xTaskGetTickCount();
    bool on = false;
    for (;;)
    {
        if (pornit && millis() - ultimaActivitate > DATA_TIMEOUT_MS)
        {
            pornit = false;
            Serial.println("[led] nu mai primesc date, opresc clipirea");
        }

        if (pornit)
        {
            on = !on;
            digitalWrite(LED_PIN, on ? LOW : HIGH);          // aprins pe LOW
            xTaskDelayUntil(&last, pdMS_TO_TICKS(blinkMs));
        }
        else
        {
            on = false;
            digitalWrite(LED_PIN, HIGH);                     // stins
            xTaskDelayUntil(&last, pdMS_TO_TICKS(100));      // verifică des dacă s-a dat START
        }
    }
}

// Apelată de clientul MQTT pentru fiecare mesaj de pe topicul "comanda"
void command_received(const char *text)
{
    char buf[COMMAND_MAX_LEN];
    strncpy(buf, text, COMMAND_MAX_LEN - 1);
    buf[COMMAND_MAX_LEN - 1] = '\0';
    xQueueSend(commandQueue, buf, 0);
}

// Apelată de clientul MQTT pentru fiecare distanță primită (vezi connection.h)
void distance_received(const char *text)
{
    char buf[COMMAND_MAX_LEN];
    strncpy(buf, text, COMMAND_MAX_LEN - 1);
    buf[COMMAND_MAX_LEN - 1] = '\0';
    xQueueOverwrite(distanceQueue, buf);   // coada are 1 element: rămâne doar ultima valoare
}

void IRAM_ATTR button_isr(void)
{
    uint32_t now = xTaskGetTickCountFromISR() * portTICK_PERIOD_MS;
    BaseType_t woken = pdFALSE;
    xQueueSendFromISR(buttonQueue, &now, &woken);
    portYIELD_FROM_ISR(woken);
}

void run_ButtonTask(void *arg)
{
    uint32_t ultimaApasare = 0;
    bool prima = true;
    for (;;)
    {
        uint32_t ts;
        xQueueReceive(buttonQueue, &ts, portMAX_DELAY);

        if (!prima && ts - ultimaApasare < MIN_INTERARRIVAL_MS)
        {
            Serial.printf("[buton] respins: au trecut doar %lu ms\n", (unsigned long)(ts - ultimaApasare));
            continue;   // bounce sau apăsări prea dese
        }
        prima = false;
        ultimaApasare = ts;

        mqtt_publish("comanda", "PRESSED");   // -> ssatr/susan-dominic/server/comanda
        Serial.println("[buton] PRESSED trimis pe MQTT");
    }
}

void setup()
{
    Serial.begin(115200);
    Serial.setTxTimeoutMs(0);
    uint32_t t = millis();
    while (!Serial && millis() - t < 3000)
    delay(10);
    delay(200);
    Serial.printf("=== STUDENT %s, DEVICE_ID %s ===\n", STUDENT, DEVICE_ID);

    pinMode(LED_PIN, OUTPUT);

    wifi_connect();
    time_sync();

    distanceQueue = xQueueCreate(1, sizeof(char[COMMAND_MAX_LEN]));   // înainte de mqtt_start()
    buttonQueue = xQueueCreate(10, sizeof(uint32_t));
    commandQueue = xQueueCreate(5, sizeof(char[COMMAND_MAX_LEN]));


    mqtt_start();

    xTaskCreate(run_DistanceReaderTask, "DistanceReader", 4096, NULL, 4, NULL);// determina cat de repede sa se schimbe viteza de clipire dar nu si realizeaza clipirea
    xTaskCreate(run_LedBlinkTask, "LedBlink", 4096, NULL, 5, NULL); // pentru a face ledul sa clipeasca
    xTaskCreate(run_ButtonTask, "ButtonTask", 4096, NULL, 6, NULL);// pentru inregistrarea si trimiterea "PRESSED" la apasarea butonului

    xTaskCreate(run_CommandTask, "CommandTask", 4096, NULL, 4, NULL);// Citirea comenzii "START" de pornire a clipirii de la Aplicatia Java,

    attachInterrupt(digitalPinToInterrupt(BUTTON_PIN), button_isr, FALLING);

}

void loop()
{
    delay(1000);
}