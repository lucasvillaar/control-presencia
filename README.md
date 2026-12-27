# Control de presencia — Ingeniería del Software II (ULPGC)

Sistema para registrar la asistencia de personas, definir sus horarios y consultar si los cumplen. Contempla distintos tipos de horario: corrido de oficina, partido de tienda o restaurante, y turnos o guardias de un hospital.

> **Estado:** en desarrollo. Este documento describe el diseño previsto y se irá completando con cada funcionalidad.

## Requisitos

- **JDK 21 o superior**
- **Apache Maven 3.9+** (también sirve el que incluye IntelliJ IDEA)

## Compilar y ejecutar las pruebas

```bash
mvn test
```

## Arquitectura prevista

```mermaid
flowchart LR
    F["Fichaje"] -->|"HTTP + JSON"| B["Backend"]
    C["Consulta"] -->|"HTTP + JSON"| B
    H["Horarios"] -->|"HTTP + JSON"| B
    B --> D[("SQLite")]
```

| Parte | Responsabilidad |
|-------|-----------------|
| Fichaje | Registrar entradas y salidas y mostrar el estado actual |
| Consulta | Ver registros e incidencias por persona y periodo |
| Horarios | Definir horarios, turnos y guardias, y asignarlos |
| Backend | Aplicar las reglas de horario, calcular la presencia y guardar los datos |

El backend seguirá una arquitectura hexagonal: el dominio y los casos de uso no dependen de HTTP ni de la base de datos, que se conectan mediante puertos y adaptadores. Los frontends no acceden a la base de datos.

## Ramas

`main` contiene la versión evaluable. Cada funcionalidad se desarrolla en su propia rama y se integra cuando está completa.
