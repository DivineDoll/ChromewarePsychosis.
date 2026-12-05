<p align="center">
  <img src=".github/logo.png" alt="Chromeware Psychosis" width="220">
</p>

<h1 align="center">Chromeware Psychosis</h1>

<p align="center"><b>Addon de Create: Chromeware.</b><br>
Cuanto más cromo llevas, más cerca estás de perderte.</p>

<p align="center">NeoForge 1.21.1 · Create 6.0+ · Chromeware 1.3.x</p>

---

## De qué va
Chromeware Psychosis le da consecuencias y mucho más estilo al cromo. Si te pasas de implantes, la **cibersicosis** te consume y no hay vuelta atrás fácil. Si lo llevas bien, tus implantes se vuelven armas, cuerdas y animaciones propias, y con el **Chip de Capri** te sigue una presencia flotante entre rayos.

Es un mod aparte (`chromeware_psychosis`); convive con tu `chromeware-clinic`.

## Cibersicosis
- **Disfraces:** con cibersicosis, mascotas y animales se ven como zombie, husk, esqueleto, araña, creeper o drowned; aldeanos y comerciantes, como pillagers.
- **Irreversible:** si Chromeware la quita (inmunosupresor militar, morir), vuelve.
- **Única cura:** quitarte casi todo el chrome. Solo valen los implantes de `averageImplants` (por defecto Kiroshi básico, biomonitor y prótesis). Tu humanidad sube poco a poco (`recoveryPerMinute`) hasta `releaseAtHumanity`; si metes más chrome, la recuperación se pausa.
- **Calma:** una mascota tuya a menos de `petCalmRange` bloques te calma mientras esté cerca. Un inmunosupresor también (estándar 60 s, militar 180 s). Ninguna de las dos cura.
- **Ojos por toda la pantalla** en cibersicosis total (`psychoEyes`).
- **Matar a tu mascota:** ilusión de la mascota, cámara distorsionada y los ojos de tu skin por los bordes.

## Implantes con vida propia
- **Sandevistan:** al activarlo se reproduce tu GIF. Usarlo de 3 a 8 veces (al azar) en 20 min provoca sobrecarga (lentitud, debilidad, veneno, ceguera) y luego un tiempo de espera (`overloadCooldownSeconds`, 90 s). El GIF se decodifica en segundo plano y pesa ~0.5 MB.
- **Mantis Blades:** con las dos instaladas, acercarte a una pared alta avanzando (`autoClimb`) saca las cuchillas, que se echan hacia atrás y se clavan. Adelante/atrás sube y baja, izquierda/derecha te mueve de lado, y mirar a un lado te cuelga de una sola cuchilla. Salto te impulsa; Agacharse (o atacar + usar) te suelta. Cada clavada deja un rayón en el bloque (`scratchMarks`, solo visual, 5 min).
- **Monowire (tecla `G`):** con el Monowire desplegado lanzas su cable (dibujado con el renderizador de Chromeware) hacia donde miras; al engancharse te jala al punto. En primera persona: echas la muñeca atrás, la lanzas al frente y la mantienes tensa mientras la otra mano se apoya atrás. Otra vez `G`, Agacharse o Saltar lo suelta (`[ropes] enabled`).
- **Inyección de inmunosupresor:** animación de dos brazos: agarras la jeringa y te la clavas en el otro brazo; animación propia en primera persona: sacas la jeringa, extiendes el otro antebrazo, clavas, presionas y retiras.

## Chip de Capri
`chromeware_psychosis:capri_chip` — se usa con **clic derecho**, sin clínica.
1. Lo agarras y te lo insertas en el socket de la sien (2 s, en primera persona).
2. Capri aparece **flotando detrás de ti**, siguiéndote, con halo morado y **astillas** rojas, negras y verdes. Tiene animaciones: reposo flotando, caminar, correr y en el aire.

Aún sin habilidades (vendrán después).

## Kit de clínica
`chromeware_psychosis:clinic_kit` — coloca de un clic una clínica armada (silla, brazo de Create y mecanismos). Receta sin forma: silla de cirugía + brazo mecánico + depot + mecanismo de precisión + engranaje. Está en la pestaña propia del addon y en Herramientas y utilidades.

## Compilar
1. Copia en `libs/`: `chromeware-1_3_0.jar` y `create-1_21_1-6_0_10.jar` (y `PlayerAnimationLibNeo.jar`, que viene dentro del jar de Chromeware en `META-INF/jarjar`). GitHub Actions lo hace solo.
2. Tu GIF va en `src/main/resources/assets/chromeware_psychosis/textures/gui/sandevistan.gif`.
3. `gradle build`. El jar queda en `build/libs/`.

## Avisos
- Compila con GitHub Actions, pero no está probado a fondo en el juego.
- Usa mixins sobre clases internas de Chromeware (`Cyberpsycho`, `Cyberpsycho$Disguise` y `Humanity`): pueden romperse con otra versión, por eso el rango está limitado a 1.3.x.
- El GIF se estira a pantalla completa y se reduce a 640 px de ancho.
- Ajusta `averageImplants` con los ids reales de tus implantes (`chromeware:<id>`).
- Las ilusiones de Chromeware (Wither, Warden, mascotas muertas, otro jugador) no se tocan.
