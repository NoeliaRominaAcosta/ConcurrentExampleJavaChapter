# Teoría y Conceptos de Concurrencia Aplicados

Este documento profundiza en los conceptos teóricos de concurrencia implementados en este proyecto, explicando el "porqué" detrás de las decisiones de diseño y las herramientas utilizadas.

---

## 1. Gestión de Tareas y Thread Pools

### 1.1. ExecutorService: ¿Por qué no `new Thread()`?

En aplicaciones simples, crear hilos manualmente (`new Thread(new Runnable()).start()`) puede parecer suficiente. Sin embargo, en sistemas robustos, este enfoque tiene desventajas significativas:

-   **Costo de Creación**: Crear y destruir hilos es una operación costosa para el sistema operativo.
-   **Gestión de Recursos**: Un número ilimitado de hilos puede agotar la memoria y la CPU del sistema, llevando a una degradación del rendimiento o a fallos.
-   **Complejidad del Ciclo de Vida**: Gestionar manualmente el ciclo de vida de muchos hilos es complejo y propenso a errores.

El **`ExecutorService`** es una abstracción de alto nivel que soluciona estos problemas. En lugar de gestionar hilos, gestionamos tareas (`Runnable` o `Callable`).

**En este proyecto:**
-   Se utiliza `Executors.newFixedThreadPool(int nThreads)` para los procesadores de órdenes. Esto crea un **pool de hilos de tamaño fijo**, lo que nos permite controlar la carga de trabajo y evitar el agotamiento de recursos. Los hilos de este pool se reutilizan para ejecutar múltiples tareas, amortizando el costo de su creación.
-   Se utiliza `Executors.newCachedThreadPool()` para los clientes (productores). Este pool crea hilos según sea necesario y los reutiliza si están disponibles, ideal para una gran cantidad de tareas cortas y esporádicas.

### 1.2. Tareas Asíncronas: `Callable` y `Future`

Una tarea puede ser un `Runnable` (no devuelve resultado) o un `Callable` (devuelve un resultado).

-   **`Runnable`**: Usado en `OrderProducer`. La tarea del productor es simplemente colocar una orden en la cola. No necesitamos que devuelva un valor, por lo que `Runnable` es suficiente ("dispara y olvida").
-   **`Callable<V>`**: Usado en `OrderProcessor`. Queríamos que cada tarea de procesamiento nos informara si tuvo éxito o no. Al implementar `Callable<ProcessingResult>`, cada `OrderProcessor` devuelve un objeto `ProcessingResult` que contiene la orden y su estado final.

Cuando se envía un `Callable` a un `ExecutorService` con `submit()`, este devuelve un objeto **`Future<V>`**.

-   **`Future`**: Es una promesa de un resultado que estará disponible "en el futuro". Permite a la aplicación principal lanzar una tarea asíncrona y continuar con otro trabajo. Más tarde, puede llamar a `future.get()` para obtener el resultado (bloqueándose si aún no está listo). En nuestro `Main`, recopilamos todos los `Future`s y esperamos sus resultados al final para generar un reporte completo.

---

## 2. Seguridad de Threads y Sincronización

### 2.1. Condiciones de Carrera (Race Conditions)

Una condición de carrera ocurre cuando múltiples hilos acceden a un recurso compartido y al menos uno de ellos lo modifica, y el resultado final depende del orden (no determinista) en que los hilos se ejecutan.

**En este proyecto:**
La sección crítica es la actualización del stock en `StockManager`. Consideremos el método `decreaseStock` sin un bloqueo:

```java
// Lógica vulnerable sin bloqueo
int currentStock = stock.get(productId); // Hilo A lee 10
if (currentStock >= quantity) {          // Hilo A ve que 10 >= 5, es cierto
    // El planificador de hilos detiene al Hilo A y ejecuta al Hilo B
    // Hilo B lee 10, ve que 10 >= 5, es cierto
    // Hilo B escribe 10 - 5 = 5 en el stock y termina
    // El Hilo A se reanuda y escribe 10 - 5 = 5 en el stock
    stock.put(productId, currentStock - quantity);
}
```
El resultado final es 5, pero se procesaron dos órdenes de 5. El stock debería ser 0. Se ha "perdido" una actualización.

### 2.2. Mecanismos de Bloqueo: `ReentrantLock`

Para prevenir las condiciones de carrera, debemos asegurar la **exclusión mutua**: solo un hilo puede estar dentro de la sección crítica a la vez.

-   **`synchronized`**: Es el mecanismo de bloqueo más básico de Java. Es fácil de usar pero tiene limitaciones (es un bloqueo no interrumpible, siempre es "injusto", etc.).

-   **`ReentrantLock`**: Es una implementación de `Lock` más flexible y potente del paquete `java.util.concurrent`. Se eligió en `StockManager` por varias razones:
    1.  **Claridad y Control Explícito**: El código es más legible. El bloqueo se adquiere con `lock()` y se libera con `unlock()`. El patrón `try-finally` es una práctica estándar que garantiza que el bloqueo se libere siempre, incluso si ocurre una excepción.
    2.  **Flexibilidad (Aunque no se use aquí)**: `ReentrantLock` ofrece funcionalidades avanzadas como `tryLock()` (intentar adquirir un bloqueo sin esperar), bloqueos interrumpibles y la capacidad de configurar una política de "justicia" (los hilos que más tiempo llevan esperando tienen prioridad).

### 2.3. Colecciones Thread-Safe

No todas las operaciones sobre recursos compartidos necesitan un bloqueo tan restrictivo. Java ofrece colecciones diseñadas para la concurrencia.

-   **`ConcurrentHashMap`**: Se usa para almacenar el stock. A diferencia de un `HashMap` (que fallaría de forma impredecible en un entorno multihilo), `ConcurrentHashMap` permite lecturas concurrentes sin bloqueo y utiliza un mecanismo de bloqueo granular para las escrituras. Esto significa que dos hilos pueden actualizar dos productos diferentes simultáneamente sin interferir entre sí, mejorando el rendimiento.
-   **`BlockingQueue`**: Se discute en la siguiente sección.

---

## 3. Coordinación de Threads

### 3.1. El Patrón Productor-Consumidor

Este es uno de los patrones de concurrencia más fundamentales. Resuelve el problema de cómo un conjunto de hilos (Productores) puede pasar trabajo de forma segura y eficiente a otro conjunto de hilos (Consumidores).

**En este proyecto:**
-   **Productores**: Las tareas `OrderProducer`. Su trabajo es crear un objeto `Order`.
-   **Consumidores**: Las tareas `OrderProcessor`. Su trabajo es procesar una `Order`.
-   **Búfer Compartido**: La `BlockingQueue<Order>`. Actúa como un canal de comunicación sincronizado entre productores y consumidores.

### 3.2. `BlockingQueue`: La Magia de la Coordinación

Implementar manualmente la lógica de un búfer compartido (con `wait()`, `notify()` y bloqueos) es complejo y propenso a errores. `BlockingQueue` lo simplifica enormemente:

-   **Si un productor intenta añadir un elemento a una cola llena (`put`)**: El hilo del productor se bloquea automáticamente hasta que haya espacio disponible. Esto se conoce como **back-pressure** (contrapresión) y previene que los productores abrumen a los consumidores.
-   **Si un consumidor intenta tomar un elemento de una cola vacía (`take`)**: El hilo del consumidor se bloquea automáticamente hasta que un productor añada un nuevo elemento. Esto es mucho más eficiente que el "busy-waiting" (un bucle que comprueba constantemente si hay nuevos elementos).

En nuestro proyecto, la `LinkedBlockingQueue` gestiona toda la sincronización necesaria para pasar las órdenes de los clientes a los procesadores de forma segura.

---

## 4. Principios de Diseño Aplicados

### 4.1. Patrón Strategy

Durante la refactorización, se introdujo el Patrón Strategy para manejar los diferentes tipos de órdenes.

-   **Problema**: Inicialmente, el `OrderProcessor` solo sabía cómo procesar compras (reduciendo el stock). Añadir la lógica para devoluciones habría requerido modificar su código con un `if/else` o un `switch`.
-   **Solución**: Se creó la interfaz `ProcessingStrategy`. Clases como `PurchaseStrategy` y `ReturnStrategy` implementan esta interfaz. El `OrderProcessor` ahora simplemente selecciona la estrategia correcta basada en el `OrderType` de la orden y la ejecuta.
-   **Beneficio**: Esto sigue el **Principio Abierto/Cerrado** de SOLID. El sistema está "abierto a la extensión" (podemos añadir nuevos tipos de órdenes como `ReservationStrategy` sin tocar el código existente) pero "cerrado a la modificación" (no necesitamos cambiar el `OrderProcessor`).
