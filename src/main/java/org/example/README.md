# SCPI Emulator

Эмулятор измерительных приборов по протоколу SCPI поверх TCP.
Приборы описываются в XML, сервер держит несколько подключений одновременно.

## Сборка и запуск
Требуется JDK 17.

    mvn package
    java -jar target/scpi-emulator.jar

## Структура
- `SCPIserverEmulator` — TCP-сервер, принимает подключения
- `TCPconnection` — обёртка над сокетом (чтение/запись строк)
- `SCPIHandler` — разбор SCPI-команд
- `SCPIdevice` — модель прибора, команды из XML