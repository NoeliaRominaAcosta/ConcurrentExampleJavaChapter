# Changelog

Todos los cambios notables en este proyecto serán documentados en este archivo.

El formato se basa en [Keep a Changelog](https://keepachangelog.com/en/1.0.0/).

---

## [v2.0.0] - 2025-11-10

Esta versión introduce una refactorización importante para mejorar la extensibilidad, la trazabilidad y la robustez del sistema a través de patrones de diseño y testing.

### Añadido
- **Patrón de Diseño Strategy**: Se añadió la interfaz `ProcessingStrategy` y las implementaciones `PurchaseStrategy` y `ReturnStrategy` para manejar diferentes tipos de órdenes.
- **Trazabilidad de Resultados**: El sistema ahora rastrea el resultado de cada orden individual.
  - Se añadió el `enum` `ProcessingStatus` y el `record` `ProcessingResult`.
- **Reporte Final Detallado**: La salida de la aplicación ahora incluye un resumen de órdenes exitosas y una lista detallada de las órdenes que fallaron.
- **Pruebas Unitarias**: Se añadió una suite de pruebas unitarias para las estrategias de procesamiento usando JUnit 5 y Mockito.
- **Pruebas de Integración**: Se añadió una prueba de integración concurrente para validar el comportamiento del sistema bajo carga y verificar la correctitud del mecanismo de bloqueo.

### Cambiado
- **Refactorización de `OrderProcessor`**: Se cambió de `Runnable` a `Callable<ProcessingResult>`. Ahora procesa una única orden y devuelve un resultado, en lugar de ejecutarse en un bucle continuo.
- **Refactorización de `Main`**: La clase principal ahora actúa como un "despachador", tomando órdenes de la cola y asignándolas a los `OrderProcessor` en el pool de hilos.
- **Refactorización de `StockManager`**: Se reemplazó el método `processStockUpdate` por dos métodos más específicos: `increaseStock` y `decreaseStock`.
- **Visibilidad de `OrderProcessor`**: Los campos se cambiaron de `private` a `protected` para facilitar la extensibilidad y las pruebas sin usar reflexión.

---

## [v1.0.0] - 2025-11-10

Versión inicial del Sistema de Procesamiento de Órdenes en Línea.

### Añadido
- **Sistema Base**: Creación de la estructura del proyecto con Maven y configuración para Java 17.
- **Entidades Principales**: `Order`, `StockManager`, `OrderProducer` y `OrderProcessor`.
- **Gestión de Hilos con `ExecutorService`**: Implementación de un `FixedThreadPool` para los consumidores y un `CachedThreadPool` para los productores.
- **Sincronización de Recursos**: `StockManager` utiliza `ReentrantLock` para garantizar la seguridad del hilo al actualizar el inventario y `ConcurrentHashMap` para almacenar los datos.
- **Patrón Productor-Consumidor**: Implementación del flujo de comunicación entre productores y consumidores a través de una `BlockingQueue`.
- **Simulación Principal**: La clase `Main` orquesta una simulación con datos ficticios para demostrar el comportamiento concurrente, incluyendo el manejo de agotamiento de stock.
