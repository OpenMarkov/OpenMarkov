# Plan: que ninguna cadena del código esté escrita a mano

**Fecha:** 9 de diciembre de 2026 · **Rama:** `development` · **Revisión:** `bd536cd3`

**Origen:** el error 622 de la [lista de errores pendientes](../../pending-errors/pending-errors.pdf), corregido en `cebf48cd`. El formato .pgmx guardaba la regla «solo variables discretas» con el texto que la ventana muestra para esa opción. Si alguien cambiaba ese texto, las redes guardadas antes perdían la regla. Manuel pidió una solución general: «no tener hardcodeada ninguna cadena».

**Estado:** terminado el 10 de diciembre de 2026. Se hicieron las fases 1, 2, 3, 4 (solo Amua) y 6; la fase 5 no se hace (decisiones D5 y D6). Los errores 634 y 635 de la lista de errores pendientes salieron del censo de la sección 2.

**Relación con otros documentos:** completa el plan de mejora de ProbModelXML, que está en las notas de trabajo de Manuel, fuera del repositorio (`~/openmarkov/doc/ProbModelXML/03-plan-de-mejora.md`). La lista fijada de la regla C es la parte de palabras del censo de su fase 1 (punto 4). Las palabras antiguas de la regla A son la tabla de alias de su fase 3 (punto 1). La comprobación contra el esquema es su fase 4 (punto 2).

---

## 1. El problema

En el código hay dos clases de cadenas que no deberían estar escritas a mano:

- **Textos para el usuario:** mensajes, etiquetas, ayudas. Su sitio son los ficheros de textos, para poder traducirlos; así lo dice la convención del proyecto.
- **Palabras que forman parte de un acuerdo.** No están para que alguien las lea, sino para que dos partes se entiendan:
  - las palabras de los formatos de fichero (.pgmx, Elvira, XMLBIF, Amua), que comparten el escritor, el lector y los ficheros ya guardados;
  - las claves con que el programa pide un texto a los ficheros de textos.

Una palabra de acuerdo se rompe sin aviso cuando está escrita en dos sitios, o cuando sale de otra cosa: del nombre de una constante o de una clase de Java, o de un texto de pantalla. Basta cambiar una de las dos partes para que deje de casar con la otra, y nada falla al compilar ni al probar.

Casos reales:

| Caso | Qué pasó |
|---|---|
| Error 622 (corregido) | El formato usaba el texto de la ventana. Sin los textos de la ventana, como en las pruebas del módulo `io`, el fichero guardaba una marca interna. |
| Error 237 (abierto) | La rama de la simulación de sucesos guardaba el árbol de sucesos excluidos como «Tree with Exclued Events». Al corregir la errata del nombre, esos ficheros dejaron de abrirse. La distribución exponencial perdió su nombre al perder la anotación que lo llevaba. |
| Reglas adicionales de una red | El fichero guarda el nombre completo de la clase de Java de cada regla (`org.openmarkov.core.model.network.constraint.…`). Mover o renombrar la clase deja esos ficheros sin abrir. |
| Umbral infinito | El lector busca «+Infinity», pero el escritor escribe lo que da Java, «Infinity». Los 63 ficheros del repositorio con un umbral infinito llevan «Infinity» (449 umbrales) y ninguno «+Infinity». La comparación del lector nunca acierta: funciona porque la lectura del número entiende las dos formas. |

## 2. Censo

Medido el 9-12-2026 sobre `bd536cd3`, solo en el código principal (sin las pruebas).

### 2.1. Palabras del .pgmx escritas a mano en el lector y en el escritor

Son 26 palabras repartidas en 46 sitios. Las marcadas con ✓ ya están en el vocabulario del formato (`XMLTags`, `XMLAttributes`, `XMLValues`), pero no se usa.

| Palabra | Para qué | Sitios | ¿En el vocabulario? |
|---|---|---:|---|
| `ProbModelXML` | elemento raíz | 4 (lector, escritor y los dos avisos de apertura) | no |
| `variable`, `state`, `numericValue` | atributos de un hallazgo de la evidencia | 7 | solo `numericValue` ✓ |
| `name`, `type` | modelo canónico, escritor 0.2 | 5 | ✓ |
| `Table`, `ICIModel` | tipo de relación, escritor 0.2 | 4 | no |
| `left`, `right` | a qué lado pertenece un umbral | 4 | ✓ |
| `-Infinity`, `+Infinity` | umbral infinito (véase la sección 1) | 2 | no |
| `utility` | papel antiguo de una relación | 2 | ✓ |
| `SymbolLT`, `SymbolGT` | «<» y «>» dentro de una expresión | 4 | no |
| `Exact` | distribución exacta, formato 1.0 | 2 | no |
| `FunctionValues` | elemento, formato 1.0 | 2 | no |
| `GeneralizedMax`, `GeneralizedMin` | nombres antiguos de dos relaciones (solo el lector) | 2 | no |
| `SameAsPrevious`, `CycleLengthShift` | nombres de relación dentro de mensajes de error | 2 | no |
| `0.2.0`, `1.0.0`, `0.2`, `1.0` | versiones del formato | 4 | no |
| `event` | único estado de una variable de suceso (lector y `Variable` de `core`) | 2 | no |

### 2.2. Palabras del .pgmx que salen del nombre de una constante o de una clase de Java

| Qué se guarda | De dónde sale la palabra | Riesgo |
|---|---|---|
| Los 22 atributos (`XMLAttributes`) y 7 de los 10 valores (`XMLValues`) | El nombre de la constante pasado a minúscula inicial (`BELONGS_TO` → `belongsTo`). | Renombrar la constante cambia el formato. |
| Tipo de variable (`VariableType.toXMLTag`), tipo de nodo (`NodeType`), papel de la relación (`PotentialRole`) | Igual, en `core`. En `NodeType` y `PotentialRole` es además el texto que devuelve `localize()`, el que se mostraría al usuario. | Renombrar o traducir cambia el formato. |
| Unidad del ciclo (`CycleLength.Unit`), tipo de análisis con varios criterios (`MulticriteriaOptions.Type`), momento de la transición (`TemporalOptions.TransitionTime`) | El escritor guarda `toString()`, que devuelve `localize()`, que hoy devuelve el nombre de la constante. El lector busca el nombre de la constante. | **Es el error 622 a la espera:** si `localize()` hace lo que su nombre promete y devuelve un texto traducido, los ficheros cambian y el lector los rechaza. |
| Criterio de coste-efectividad (`Criterion.CECriterion`), unidad del descuento (`CycleLength.DiscountUnit`) | El nombre de la constante, tal cual. | Renombrar la constante cambia el formato. |
| Reglas adicionales de la red | El nombre completo de la clase de Java. | Mover o renombrar la clase deja los ficheros sin abrir. |

### 2.3. Palabras del .pgmx que vienen de las anotaciones de `core`

Las relaciones, las distribuciones de los parámetros inciertos y los tipos de red están en listas cerradas de `core` (`PotentialUtils`, `ProbDensFunctionManager` y `NetworkTypeUtils`), y la palabra del fichero de cada uno la lleva la anotación de su clase. El módulo `io` no tiene una lista propia: toma la palabra de la anotación.

- **Tipos de red: ya está bien hecho y sirve de modelo.** Cada tipo declara tres cosas por separado: su nombre en los ficheros (`"DAN"`), el nombre que ve el usuario (`"Decision Analysis Network"`) y sus nombres antiguos. Lo único que falla es que el nombre para el usuario es un texto en inglés escrito en el código.
- **Relaciones (`@PotentialType`).** El nombre de la anotación es la palabra del fichero; se usa en 13 sitios de `io`. La anotación ya admite nombres antiguos. La ventana del nodo muestra un texto de los ficheros de textos, pero si no lo encuentra muestra la palabra del fichero.
- **Distribuciones (`@ProbDensFunctionType`).** El nombre de la anotación es a la vez la palabra del fichero y lo que muestra la lista del diálogo de incertidumbre (`UncertainValuesDialog`). Traducir la lista cambiaría el formato: es el mismo caso del 622.

### 2.4. Otros formatos

| Formato | Situación |
|---|---|
| XMLBIF | Bien: solo hay lector, con su propio vocabulario (`XMLBIFTags`, `XMLBIFAttributes`, `XMLBIFValues`) y ninguna palabra escrita a mano. |
| Elvira | El lector tiene su vocabulario (`ReservedWordTokens`, 67 palabras), pero el escritor no lo usa: `ElviraWriter` tiene 79 cadenas con letras («finite-states», «relation », «values = table(», «comment = »…). Cada palabra está escrita dos veces. |
| Amua | 74 cadenas en el exportador: `AmuaDTWriter` 38, `AmuaDTValidator` 16, `AmuaDTAssignDimensions` 10, `AmuaDTConverter` 7 y `AmuaExporter` 3. Falta separar cuáles son palabras de Amua y cuáles mensajes. |

### 2.5. Textos para el usuario escritos en el código

- **Lector del .pgmx:** unos 30 trozos de mensaje en inglés.
  - Unos 20 son descripciones del sitio del fallo («a constraint», «the variable », «a link», «a property of the network»…).
  - Siete son los avisos al abrir una red con tablas que faltan (`TablesAFileLeavesOut`).
  - El resto son trozos para unir («, », « and », « or »).
- **Ventanas:** por ejemplo, la ayuda del parámetro `nu` en `UncertainValuesDialog`, o los nombres de los tipos de red para el usuario. Una búsqueda aproximada (etiquetas, botones, ayudas y títulos con texto en inglés) encuentra al menos 70. Falta el censo de verdad.

### 2.6. Claves de los textos de las ventanas

- El código principal pide unos 690 textos con la clave escrita a mano, como `getString("NetworkVariablesPanel.…")`:

  | Módulo | Claves |
  |---|---:|
  | `gui` | 438 |
  | `learning.gui` | 117 |
  | `sensitivityAnalysis` | 60 |
  | `stochasticPropagationOutput` | 36 |
  | `costEffectiveness` | 20 |
  | `dbGenerator` | 14 |
  | otros | ≤ 3 cada uno |

- 55 de esas claves se forman uniendo trozos (49 en `gui`). Ninguna herramienta puede comprobarlas mientras sigan así.
- Una clave con una errata solo se ve en pantalla, como «>>> clave <<<».
- El proyecto ya tiene un generador que crea constantes a partir de los ficheros de textos: `@BindLocalizations`, en `annotationProcessing`, de unas 690 líneas.
  - Está comentado en los 10 módulos que tienen ficheros de textos.
  - Ya estaba así cuando el proyecto se trajo a este repositorio, el 21-07-2026.
  - No se sabe si funciona con Java 25 y los módulos de Java.
- **Lo que ya funciona y sirve de modelo:** los mensajes que se buscan por el nombre de su clase (los de las excepciones). `ValidateClassLocalizationTest` comprueba que todos están en su fichero.

## 3. La solución: tres reglas

**A. Cada palabra de acuerdo se escribe una sola vez, tal cual, en su sitio.** Nunca sale de un nombre de Java ni de un texto de pantalla.

- **Formatos.**
  - Cada formato tiene un vocabulario en `io`, con cada palabra escrita entera, como ya hace `XMLTags` con sus 101 etiquetas. Desaparecen el paso automático a minúscula inicial, `name()` y `getClass().getName()`.
  - Los conceptos cerrados de `core` que se guardan pasan por una tabla de traducción en `io`, una por formato: tipo de nodo y de variable, papel de la relación, unidades, momento de la transición, criterios.
  - El mismo concepto tiene palabras distintas en cada formato: el tipo de nodo «chance» de .pgmx y de Elvira es «nature» en XMLBIF. La palabra es del formato, no del concepto.
- **Lo que lleva su palabra en una anotación** (relaciones y distribuciones): se aplica el modelo de los tipos de red.
  - La anotación lleva la palabra del fichero, sus nombres antiguos y nada más.
  - Lo que ve el usuario viene de los ficheros de textos; la ventana nunca muestra la palabra del fichero.
- **Reglas adicionales.** No llevan anotación: son una lista cerrada en el registro de reglas de `core` (`ConstraintManager`). Cada una declara ahí su nombre propio y sus nombres antiguos, como ya proponía la fase 2 del plan de mejora. El nombre de la clase se sigue leyendo como nombre antiguo (decisión D3).
- **Palabras antiguas.** Una palabra que se deja de escribir se sigue leyendo, y está junto a la nueva, no suelta en el lector. Ejemplos: `utility`, `GeneralizedMax` y, si se decide el 237, «Tree with Exclued Events».
- **Textos para el usuario.** Solo en los ficheros de textos, incluidos los trozos de mensaje del lector.
- **Claves de textos.** El fichero de textos es el único sitio donde están; el código usa las constantes que crea el generador. Al final se hizo con una prueba, sin el generador (decisión D6).

**B. Nadie escribe una palabra de acuerdo fuera de su sitio.**

- Una prueba recorre el código de cada lector y escritor y falla si encuentra una cadena que no esté en la lista de cadenas permitidas, como hace `TheGuiDoesNotWriteToTheConsoleTest` con las escrituras en consola.
- Las cadenas permitidas son signos y separadores, expresiones regulares, nombres de `@SuppressWarnings` y el registro del formato (`@FormatType`).
- En las claves de las ventanas, el generador hace que una clave mal escrita no compile. Al final, una prueba hace que falle la batería (decisión D6).

**C. Una prueba fija las palabras de hoy.**

- **Lista fijada.** Una lista guardada con todas las palabras que cada formato escribe y lee. Cambiar una palabra obliga a cambiar la lista a propósito, y a decidir qué pasa con los ficheros antiguos: normalmente, añadir la palabra antigua.
- **Tablas completas.** Toda constante de un concepto que se guarda tiene su palabra en cada formato. Así, un tipo de nodo nuevo sin palabra hace fallar una prueba, no el fichero de un usuario.
- **Sin repeticiones.** Ninguna palabra sirve para dos cosas distintas, y ninguna relación o distribución comparte nombre con otra.
- **El esquema.** El esquema del formato (`val_v4.xsd`) no enumera hoy ningún valor. Cuando la fase 1 del plan de mejora lo rehaga, sus listas de valores se comprueban contra el vocabulario.

## 4. Lo que queda escrito como texto

- Los textos para el usuario, en sus ficheros.
- El vocabulario de cada formato, y la palabra del fichero en cada anotación.
- Los datos de las pruebas.

## 5. Fases

Cada fase va en commits independientes, cada uno con su prueba y la batería completa, como en la campaña de errores. **Ningún fichero guardado cambia:** el objetivo es cambiar dónde está escrita cada palabra, no la palabra. La lista fijada de la regla C y las pruebas de ida y vuelta lo garantizan. La única excepción son las reglas adicionales (decisión D3).

| Fase | Qué | Tamaño |
|---|---|---|
| 1 | **.pgmx, vocabulario y reglas B y C.** Llevar al vocabulario las 26 palabras de la sección 2.1. Escribir enteras las palabras de `XMLAttributes` y `XMLValues`. Hacer la prueba de cadenas del lector y del escritor y la lista fijada. | Días |
| 2 | **.pgmx, conceptos de `core`.** Las tablas de traducción de la sección 2.2 con su prueba de completitud. Desde aquí, lo que devuelva `localize()` ya no afecta al formato. Las reglas adicionales por su nombre propio (según D3). | Días |
| 3 | **.pgmx, anotaciones.** La ventana deja de mostrar la palabra del fichero: lista de distribuciones y nombre de las relaciones sin traducción. Prueba de nombres sin repetir. | Días |
| 4 | **Otros formatos.** El escritor de Elvira usa el vocabulario del lector. En Amua, separar palabras y mensajes, y comprobar las palabras en el código de Amua, como se hace siempre con lo que se exporta. XMLBIF ya cumple: solo añadirle la lista fijada. | Días |
| 5 | **Textos para el usuario en el código.** Primero los unos 30 trozos del lector del .pgmx; después el censo de las ventanas y su traslado, módulo a módulo. | Semanas, repartidas |
| 6 | **Claves de las ventanas.** Primero comprobar que el generador funciona con Java 25 y los módulos de Java. Después, módulo a módulo: cambiar las claves escritas a mano por las constantes y deshacer las 55 que se forman uniendo trozos. Es mecánico, pero largo: unas 690 claves, 438 de ellas en `gui`. | Semanas, repartidas |

Las fases 1 a 4 están decididas. Las fases 5 y 6 se exponen caso por caso antes de empezarlas (decisión D1). La fase 4 se quedó en Amua, y la fase 5 no se hace (decisión D5). La fase 6 se hizo con una prueba, no con el generador (decisión D6).

## 6. Decisiones

Tomadas por Manuel Arias el 9 de diciembre de 2026.

- **D1. Alcance.** Se empieza por los formatos de fichero (fases 1 a 4). Para los textos para el usuario y las claves de las ventanas (fases 5 y 6) la respuesta es en principio que sí, pero cada caso se expone y se decide cuando llegue.
- **D2. Dónde viven las palabras de los conceptos de `core`.** En tablas de `io`, junto al vocabulario de cada formato, con una condición: no crear dependencias nuevas.
  - Cada tabla da la palabra de cada valor de un tipo de `core` con un `switch` sin caso por defecto. Así, un valor nuevo sin palabra impide compilar `io`.
  - No hay dependencias nuevas: `io` ya depende de `core`, y el lector y el escritor ya usan los ocho tipos (tipo de nodo, tipo de variable, papel de la relación, unidad del ciclo, unidad del descuento, tipo de análisis con varios criterios, momento de la transición y criterio de coste-efectividad).
  - Se descartó poner la palabra en el propio tipo de `core`: `core` pasaría a conocer un formato de fichero, y solo serviría para uno.
- **D3. Nombre de las reglas adicionales en el fichero.** Cada regla se guarda con un nombre propio (`NoCycle`), y el nombre de la clase de Java se sigue leyendo como nombre antiguo.
  - El nombre se declara en el registro de reglas de `core`, no en una tabla de `io`: `io` solo nombra 5 de las 32 clases de reglas, y una tabla le obligaría a nombrarlas todas.
  - Es el momento más barato: el escritor guarda el nombre de la clase solo desde `9a87d8c9` (9-12-2026); antes guardaba una descripción que el lector no leía.
  - Coste: una versión anterior de OpenMarkov no abre un fichero con reglas adicionales guardado después del cambio.
  - El número de versión del formato no cambia (decidido el 10 de diciembre de 2026): el lector lee los dos nombres y el escritor guarda siempre el propio, también en 0.2. Por eso una versión anterior de OpenMarkov rechaza esos ficheros con «Constraint NoCycle does not exist or cannot be instantiated.», y no con un aviso de versión. El cambio de número queda para la versión siguiente del formato, la que prepara el plan de mejora de ProbModelXML.
- **D4. Lista de errores pendientes.** El plan no se apunta como error. Lo que puede fallar ya está en los errores 634 y 635; un defecto concreto que aparezca al hacer una fase se apunta entonces.
- **D5. Lo que se deja fuera** (decidido el 10 de diciembre de 2026, al exponer las fases 4 y 5).
  - **Escritor de Elvira:** el formato Elvira está congelado por decisión del equipo (25-07-2026): no se toca ni se retira.
  - **Lista fijada de XMLBIF:** ningún usuario llega a su lector; su registro como formato (`@FormatType`) está comentado desde que el proyecto se trajo a este repositorio. Solo lo usan pruebas.
  - **Fase 5, textos para el usuario:** toda la aplicación está en inglés por decisión del equipo, y sacar textos a los ficheros de textos solo para traducirlos no compensa. Estos textos no son palabras de acuerdo: cambiar uno no estropea ningún fichero ni ninguna clave, y moverlos no cambia nada de lo que ve el usuario. Los textos nuevos siguen el estilo del código de alrededor.
- **D6. Claves de las ventanas: una prueba en vez del generador** (decidido el 10 de diciembre de 2026, al exponer la fase 6).
  - La prueba `EveryKeyOfATextWrittenInTheCodeHasItsTextTest`, en `integrationTests`, recorre el código de todos los módulos del programa y pide a la base de textos cada clave escrita entera. Falla si alguna no tiene texto, que en la ventana se vería como «>>> clave <<<».
  - Al medirla, 24 claves escritas no tenían texto, pero ninguna llegaba a la pantalla: 23 del selector de ficheros se guardaban bajo nombres que nadie lee, y la de la tabla de criterios de decisión iba a un parámetro que no se usa. Se quitaron esas líneas antes de la prueba (`b3fb3426`); la prueba está en `0dd008d8`.
  - Se descartó el generador: está fuera de la compilación por lo menos desde julio de 2026, nadie lo ha probado con Java 25 y los módulos de Java, y cambiar unas 600 llamadas llevaría semanas para casi la misma protección. La diferencia es que una clave mal escrita hace fallar la batería, no la compilación.
  - No se comprueban las claves que se forman uniendo trozos (unas 126) ni las que se guardan en una variable (unas 139).

## 7. Lo que no conviene hacer

- Cambiar una palabra que el formato escribe hoy aprovechando el traslado, aunque sea fea o tenga una errata. Eso es la fase 3 del plan de mejora, con su número de versión.
- Hacer la fase 6 de una vez: son cientos de cambios mecánicos en las ventanas, y es mejor que cada módulo sea un commit que se pueda revisar.
- Contar con el generador sin comprobar antes que funciona: está apagado por lo menos desde julio de 2026.
