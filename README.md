# Sistema de Procesamiento de Órdenes en Línea con Java y Concurrencia

Este proyecto es una aplicación de consola en Java que simula un sistema de procesamiento de órdenes en línea. Su propósito principal es demostrar de forma práctica y robusta conceptos clave de concurrencia en Java, utilizando las herramientas del paquete `java.util.concurrent`.

El sistema simula un flujo donde múltiples clientes generan órdenes de compra y devolución, estas son añadidas a una cola central y procesadas por un conjunto de hilos trabajadores que actualizan un inventario de productos compartido.

---

### Funcionalidades Clave

- **Gestión Asíncrona de Tareas**: Utiliza un `ExecutorService` para gestionar pools de hilos, desacoplando la lógica de negocio de la creación y gestión manual de hilos.
- **Seguridad en Entornos Concurrentes (Thread Safety)**: Asegura la integridad de los datos del inventario (`StockManager`) mediante el uso de `ReentrantLock` para proteger las secciones críticas del código y prevenir condiciones de carrera.
- **Patrón Productor-Consumidor**: Implementa un flujo clásico donde los hilos "Productores" (Clientes) generan órdenes y los "Consumidores" (Procesadores) las consumen, utilizando una `BlockingQueue` como búfer sincronizado.
- **Diseño Extensible con Patrón Strategy**: El procesamiento de órdenes (ej. compras, devoluciones) se implementa con el Patrón de Diseño Strategy, lo que permite añadir nuevos tipos de transacciones sin modificar el código de los consumidores.
- **Trazabilidad de Resultados**: Cada tarea de procesamiento devuelve un `Future<ProcessingResult>`, permitiendo a la aplicación principal rastrear el resultado de cada orden individual y generar un reporte final detallado.
- **Suite de Pruebas Completa**: Incluye pruebas unitarias (con JUnit y Mockito) para la lógica de negocio y pruebas de integración para validar el comportamiento del sistema bajo carga concurrente.

---

### Requisitos

- **Java 17** o superior.
- **Apache Maven** para la gestión de dependencias y la ejecución del proyecto.

---

### Instalación y Ejecución

1.  **Clonar el Repositorio** (simulado):
    ```sh
    # En un caso real, usarías git clone. Por ahora, asegúrate de tener todos los archivos en un directorio.
    ```

2.  **Compilar el Proyecto**:
    Abre una terminal en el directorio raíz del proyecto (donde se encuentra el `pom.xml`) y ejecuta:
    ```sh
    mvn compile
    ```

3.  **Ejecutar la Simulación**:
    Utiliza el siguiente comando para ejecutar la clase principal. El uso de comillas simples es importante en algunos shells para asegurar que los argumentos se interpreten correctamente.
    ```sh
    mvn exec:java '-Dexec.mainClass=com.ordermanager.Main'
    ```

---

### Estructura del Proyecto

-   **`Main.java`**: Orquesta toda la simulación. Inicializa los componentes, crea las órdenes, gestiona los `ExecutorService`, y actúa como "Despachador" al tomar órdenes de la cola y asignarlas a los procesadores. Finalmente, genera el reporte de resultados.
-   **`model/`**: Contiene las clases de datos.
    -   `Order.java`: Un `record` que representa una orden (de compra o devolución).
    -   `ProcessingResult.java`: Un `record` que encapsula el resultado de procesar una orden.
-   **`inventory/StockManager.java`**: Gestiona el inventario de productos. Es el recurso compartido y su acceso está protegido mediante un `ReentrantLock` para garantizar la consistencia de los datos.
-   **`producer/OrderProducer.java`**: Representa a un cliente que coloca una orden en la `BlockingQueue`. Actúa como el "Productor".
-   **`consumer/OrderProcessor.java`**: Tarea `Callable` que procesa una única orden. Utiliza el patrón Strategy para decidir cómo procesarla. Actúa como el "Worker" o "Consumidor".
-   **`strategy/`**: Contiene las implementaciones del patrón Strategy.
    -   `ProcessingStrategy.java`: Interfaz para las diferentes lógicas de procesamiento.
    -   `PurchaseStrategy.java` / `ReturnStrategy.java`: Implementaciones para compras y devoluciones.
-   **`src/test/`**: Contiene las pruebas unitarias y de integración.

---

### Demostración Rápida

La simulación está configurada con datos ficticios para demostrar un escenario de alta contención. Múltiples órdenes de compra para el mismo producto (`P101`) son generadas, excediendo el stock inicial.

-   **Condición de Carrera Simulada**: Sin el `ReentrantLock` en `StockManager`, múltiples hilos podrían leer el stock restante, decidir que pueden procesar su orden y reducir el stock, resultando en un inventario negativo e inconsistente.
-   **Coordinación de Hilos**: La `BlockingQueue` asegura que los procesadores esperen eficientemente si no hay órdenes y que los productores esperen si la cola está llena.
-   **Resultado Final**: Gracias a la sincronización correcta, algunas órdenes fallarán predeciblemente cuando el stock se agote. El reporte final mostrará exactamente qué órdenes fallaron, y el stock final será consistente, demostrando que el sistema es robusto.

```
--- Generating Final Report ---
Total Orders Processed: 7
  - Successful: 6
  - Failed: 1

--- Failed Order Details ---
  - Order ID: 1, Client: C1, Product: P101, Qty: 2, Type: PURCHASE

--- Final Stock Status ---
Product: [P103] Teclado Mecánico, Final Quantity: 29
Product: [P102] Monitor 4K, Final Quantity: 12
Product: [P101] Laptop Gamer, Final Quantity: 1
```
Este resultado (que puede variar por la naturaleza no determinista de la concurrencia) prueba que el sistema manejó el agotamiento de stock de forma segura.
