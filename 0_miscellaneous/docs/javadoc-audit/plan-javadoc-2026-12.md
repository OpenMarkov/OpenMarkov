# Plan: diagramas del Javadoc, diagramas en el HTML y Javadoc del resto de módulos

**Rama:** `development`. **Fecha:** 2 de diciembre de 2026.

Este plan tiene tres partes, en este orden:

1. Dibujar cuatro diagramas nuevos en el Javadoc de `core`.
2. Conseguir que los diagramas salgan en las páginas HTML que genera Maven.
3. Revisar el Javadoc del resto de módulos, como ya se ha hecho con `core`.

## Punto de partida

El Javadoc de `core` está revisado. Son 11 commits, de `284e70ca` a `0eeae54c`, que solo cambian
comentarios. La herramienta `javadoc` daba 33 problemas en `core` y ahora no da ninguno. El trabajo lo
hicieron 11 agentes en paralelo, con un gasto de 3,3 millones de tokens.

El criterio es el acordado el 2 de diciembre:

- Toda clase o interfaz pública lleva una o dos líneas que dicen qué es.
- Un método solo lleva comentario si su nombre y su firma no dicen ya lo que necesita saber quien lo
  llama.
- Cada frase se comprueba contra el código.
- Se quita la historia («antes hacía…»), pero se conservan `@author`, `@version`, `@since` y las
  referencias a la lista de errores, como «(error 28)».

Los diagramas se escriben en PlantUML (un lenguaje de texto que dibuja diagramas UML, *Unified Modeling
Language*). El fichero `.puml` y la imagen `.png` que se genera a partir de él van en la carpeta
`doc-files/` del paquete, y el Javadoc enlaza la imagen con `<img>`. Así están ya
`core/.../model/network/doc-files/domain-model.puml` y `core/.../action/base/doc-files/edit-lifecycle.puml`.

## Cómo se trabaja en las tres partes

- **Defectos de código.** Los que aparecen al leer el código se anotan y no se corrigen dentro de este
  plan. Pasar alguno a la lista de errores pendientes es una decisión aparte.
- **Batería de pruebas.** Se pasa entera (`mvn test --batch-mode`) en la pantalla aparte Xephyr `:99`,
  para que ninguna ventana de prueba se abra en el escritorio.
- **Diagramas (parte 1) y cambio del `pom.xml` (parte 2).** Cada uno es un cambio propio: batería,
  commit y push.
- **Revisión de módulos (parte 3).**
  - Hay un commit por grupo de paquetes.
  - La batería se pasa una vez por módulo, antes de su último commit.
  - El push se hace al terminar cada módulo.
  - Se trabaja así porque solo cambian comentarios.

## Parte 1. Los cuatro diagramas

| # | Diagrama | Tipo | Dónde va | Desde dónde se enlaza |
|---|---|---|---|---|
| 1 | Jerarquía de `Potential` | Clases | `core/.../model/network/potential/doc-files/potential-hierarchy.puml` | `package-info.java` nuevo del paquete `potential` |
| 2 | Familia `TableWithEvents` | Clases | `core/.../model/network/potential/doc-files/table-with-events.puml` | Comentario de la clase `TableWithEvents` |
| 3 | Distribuciones de probabilidad | Clases | `core/.../model/network/modelUncertainty/doc-files/prob-dens-functions.puml` | `package-info.java` nuevo del paquete `modelUncertainty` |
| 4 | Un árbol `TreeADDPotential` | Objetos | `core/.../model/network/potential/treeadd/doc-files/treeadd-example.puml` | `package-info.java` nuevo del paquete `treeadd` |

**Qué enseña cada diagrama:**

1. **Jerarquía de `Potential`.** Las subclases de `Potential` agrupadas por familias: tablas, modelos
   canónicos ICI (*independence of causal influence*, independencia de la influencia causal), modelos
   lineales generalizados, árboles, tablas con eventos y el resto de subclases directas. Hay un borrador
   que se vuelve a comprobar contra el código antes de subirlo.
2. **Familia `TableWithEvents`.** `TableWithEvents`, `TransitionTablePotential`,
   `UnivariateDistrPotential`, `TableWithFunctions` y `AugmentedProbTable`. Para cada clase se ven las
   tablas internas que guarda, la variable derivada «Events» y la pseudovariable de la distribución. Son
   las piezas que cada clase tiene que rehacer al copiarse (constructor de copia, `deepCopy`,
   `setVariables`, `replaceVariable`), y eso el texto no lo deja ver.

   Este diagrama se enlaza desde la clase y no desde el paquete, porque solo trata de esa familia y
   porque el paquete ya enlaza el diagrama 1.
3. **Distribuciones de probabilidad.** La jerarquía de `ProbDensFunction`, que hoy tiene 34 subclases
   entre los dos paquetes. El diagrama marca:
   - las que registra `ProbDensFunctionManager` (anotación `@ProbDensFunctionType`);
   - las que registra `ParametrizedFunctionManager` (anotación `@ParametrizedFunctionType`);
   - las que no registra ninguno de los dos, como `ErlangFunction`;
   - las parejas casi duplicadas, como `ExactFunction` / `ExactFunctionDES` y `NormalFunction` /
     `NormalFunctionDES`.
4. **Un árbol `TreeADDPotential`.** Un ejemplo pequeño con una variable en la raíz, sus ramas con sus
   estados, una rama etiquetada y otra rama que remite a ella en vez de repetir el subárbol. Los nombres
   de los campos se toman del código.

**Pasos de cada diagrama:**

1. Comprobar contra el código las clases, la herencia y los campos que aparecen.
2. Escribir el `.puml` y generar el `.png` con PlantUML.
3. Escribir el `package-info.java` o el comentario de la clase, con una o dos frases sobre el paquete y
   el enlace a la imagen.
4. Comprobar que `javadoc` sigue sin problemas en `core`.
5. Pasar la batería, hacer el commit y el push.

Hasta que se haga la parte 2, estos diagramas se ven en el código fuente y en el IDE, pero no en el
HTML que genera Maven.

## Parte 2. Diagramas en el HTML que genera Maven

**El problema.** `mvn javadoc:javadoc` no copia las carpetas `doc-files/` al HTML, así que las
imágenes enlazadas no aparecen. Hoy afecta a `domain-model.png` y `edit-lifecycle.png`, y afectará a
los cuatro diagramas de la parte 1.

**La causa.** En un proyecto con módulos de Java (los que tienen `module-info.java`), el plugin de
Javadoc 3.6.3 pasa a `javadoc` la lista de ficheros uno por uno. `javadoc` solo copia `doc-files/`
cuando recibe paquetes o módulos. Se comprobó con un módulo de prueba el 2 de diciembre.

**Lo probado que no sirve:**

- **La versión 3.11.2 del plugin.** Tampoco copia `doc-files/`, y además cambia la carpeta de salida a
  `target/reports/apidocs`.
- **El «modo antiguo» del plugin (`legacyMode`).** Pasa paquetes, pero `javadoc` encuentra igualmente
  `module-info.java` y falla: 28 errores en `core`. Excluir `module-info.java` no lo evita.
- **Apuntar `javadocDirectory` a `src/main/java`.** No copia nada.

**La propuesta.** Copiar las carpetas `doc-files/` con el plugin de recursos de Maven
(`maven-resources-plugin`, versión 3.3.1, la que ya usa el proyecto):

- Se copian de `src/main/java/**/doc-files/**` a `target/site/apidocs/<nombre del módulo>/`, que es
  donde el HTML las busca.
- La copia va en la fase `generate-sources`. `javadoc:javadoc` ejecuta esa fase antes de empezar, así
  que la copia ocurre también cuando se lanza solo el Javadoc.
- Se probó en el módulo de prueba: la imagen queda en su sitio y la página la enlaza bien.

**Cambio en los `pom.xml`:**

- El `pom.xml` raíz define la copia en `pluginManagement`.
- Cada módulo que tiene carpetas `doc-files/` declara el plugin y el nombre de su módulo de Java en una
  propiedad, porque el HTML pone cada módulo en su propia carpeta. Hoy son `core`
  (`org.openmarkov.core`), `gui` (`org.openmarkov.gui`) y `inference` (`org.openmarkov.inference`).
- Los demás módulos no cambian.
- El coste es copiar unas pocas imágenes en cada compilación. No cambia el jar de la aplicación.

**Comprobación:**

1. Generar el Javadoc de `core`, `gui` e `inference` con `mvn compile javadoc:javadoc`.
2. Abrir las páginas de los paquetes que tienen diagrama y ver que la imagen aparece.
3. Pasar la batería, hacer el commit y el push.

**Lo que se verá por primera vez.** Con el arreglo salen también tres imágenes antiguas que hoy no se
ven:

- `core/.../model/network/constraint/doc-files/carmen-networks-constraints.gif`, que está anticuada:
  nombra paquetes `carmen.networks` y clases que ya no existen;
- `inference/.../huginPropagation/doc-files/hugin.gif`;
- `gui/.../configuration/doc-files/configuration.gif`.

Qué hacer con ellas se decide aparte (ver «Decisiones abiertas»).

## Parte 3. Javadoc del resto de módulos

**Orden:** `io`, `inference` con `inference.des`, `gui` y después el resto.

| Módulo | Ficheros | Líneas | Problemas de `javadoc` | Agentes previstos |
|---|---:|---:|---:|---:|
| `io`, sin Elvira | 56 | 10 198 | 9 | 2 |
| `inference` + `inference.des` | 83 | 13 879 | 12 | 3 |
| `gui` | 424 | 83 809 | 33 | 14 |
| `learning.algorithm`, `learning.core`, `learning.metric`, `learning.gui` | 91 | 14 626 | 5 | 3 |
| `bnEvaluation` | 41 | 6 301 | 0 | 1 |
| `full`, `integrationTests`, `costEffectiveness`, `stochasticPropagationOutput`, `dbGenerator`, `sensitivityAnalysis`, `resttemplate` | 78 | 7 968 | 1 | 2 |
| **Total** | **773** | **136 781** | **60** | **25** |

`annotationProcessing` queda fuera, porque está desactivado en el `pom.xml` raíz y no se compila. También
quedan fuera los paquetes de Elvira de `io` (13 ficheros, 7 579 líneas), porque el equipo decidió no tocar
ese formato. Las
líneas cuentan solo `src/main/java`. Las pruebas no se revisan.

**Coste previsto.** En `core` se gastaron unos 53 tokens por línea. Con ese ritmo, el resto son unos
7,2 millones de tokens, de los que `gui` se lleva unos 4,4.

**Cómo se reparte.**

- Cada agente recibe unas 6 000 líneas de paquetes completos, como en `core`.
- Se lanzan como mucho 11 a la vez.
- Todos siguen las mismas instrucciones que en `core`.
- Los paquetes de cada agente se deciden al lanzar cada módulo.

**Pasos de cada grupo de paquetes:**

1. Un programa quita los comentarios del fichero antiguo y del nuevo y compara lo que queda. Así se
   comprueba que no ha cambiado nada fuera de los comentarios.
2. Se leen a mano algunos cambios del grupo, y todos los comentarios cuyo significado haya cambiado.
3. Se hace el commit.
4. Se anotan los defectos de código que haya visto el agente.

**Al terminar cada módulo:**

1. Se comprueba que `javadoc` ya no da ningún problema en el módulo.
2. Se pasa la batería.
3. Se hace el push.

**Diagramas del resto de módulos.** Los agentes señalan dónde un diagrama explicaría algo que el texto
no puede. El documento de marzo de 2026,
[`candidatos-diagramas-uml.tex`](candidatos-diagramas-uml.tex), ya propone candidatos para `inference`,
`gui`, `learning`, `io`, `bnEvaluation` y `sensitivityAnalysis`. Las propuestas nuevas se cotejan con
él. Ningún diagrama se dibuja sin visto bueno.

## Decisiones abiertas

1. **Las tres imágenes antiguas de la parte 2.** Para cada una: quitarla, sustituirla por un diagrama
   PlantUML o dejarla.
2. **`core/.../inference/tasks/tasks.puml`.** Existe, pero no tiene imagen generada y nada lo enlaza.
3. **Los defectos de código.** Los anotados durante la revisión de `core` y los que salgan en el resto
   no se corrigen dentro de este plan.
