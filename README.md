# Chromeware Psychosis (addon de Create: Chromeware 1.3.x)

Addon de Create: Chromeware que lleva el cromo al límite: cibersicosis irreversible, Sandevistan con tu propio GIF y sobrecarga, Mantis Blades que trepan paredes, cuerdas de Monowire con la tecla G y el Chip de Capri, un implante que se usa con clic derecho y hace flotar a Capri detrás de ti entre rayos.

NeoForge 1.21.1 · requiere Create 6.0+ y Chromeware 1.3.x.
Es un mod aparte (`chromeware_psychosis`); convive con tu `chromeware-clinic`.

## Qué hace
1. **Disfraces**: con cibersicosis, mascotas y animales se ven como zombie/husk/esqueleto/araña/creeper/drowned; aldeanos y comerciantes como pillagers (con ballesta).
2. **Irreversible**: si Chromeware la quita (inmunosupresor militar, morir), se vuelve a poner.
3. **Única cura**: quitarte casi todo el chrome. Solo se permiten los implantes de la lista `averageImplants` (por defecto: Kiroshi básico, biomonitor y prótesis). Con eso tu humanidad sube poco a poco (`recoveryPerMinute`) hasta `releaseAtHumanity`. Si metes más chrome, la recuperación se pausa.
4. **Calma**: una mascota propia a menos de `petCalmRange` bloques te calma mientras esté cerca. Un inmunosupresor también te calma un rato (estándar 60 s, militar 180 s). Ninguna de las dos cosas cura.
5. **Ojos por toda la pantalla**: en cibersicosis total (sin calmar) ves los ojos de tu skin por todos lados (`psychoEyes`).
6. **Matar a tu mascota**: ilusión de la mascota, cámara distorsionada y los ojos de tu skin por los bordes de la pantalla.
7. **Sandevistan**: al activarlo se reproduce tu GIF; usarlo 3–8 veces (al azar) en 20 min provoca sobrecarga (lentitud, debilidad, veneno, ceguera) y luego un tiempo de espera sin poder usarlo (`overloadCooldownSeconds`, 90 s por defecto). El GIF se decodifica en segundo plano y pesa ~0.5 MB.
8. **Escalada con Mantis Blades**: con las dos Mantis instaladas, basta acercarte a una pared alta avanzando (`autoClimb`): las cuchillas salen solas, se echan hacia atrás y se clavan. Adelante/atrás sube y baja, izquierda/derecha te mueve de lado, mirar hacia un lado te cuelga de una sola cuchilla (Salto te lanza hacia donde miras), Salto te impulsa, y Agacharse (o atacar + usar) te suelta; las cuchillas se guardan solas poco después. Cada clavada deja un rayón en el bloque (`scratchMarks`, solo visual en tu pantalla, dura 5 min).
9. **Cable del Monowire** (tecla `G`, configurable): con el Monowire instalado y desplegado, lanza su cable (dibujado con el renderizador del propio Chromeware) a donde miras; al engancharse te jala hacia el punto. Tecla otra vez, Agacharse o Saltar los suelta (`[ropes] enabled`).
10. **Inyección de inmunosupresor**: animación propia de dos brazos (agarra la jeringa y se la clava en el otro brazo). Reemplaza `chromeware:player_animations/syringe.json` (solo `syringe_self`).

## Compilar
1. Copia a `libs/`: `chromeware-1_3_0.jar` y `create-1_21_1-6_0_10.jar`.
2. Tu GIF va en `src/main/resources/assets/chromeware_psychosis/textures/gui/sandevistan.gif`.
3. `gradle build` (o abre la carpeta en IntelliJ). El jar queda en `build/libs/`.

## Aviso
- Compila con GitHub Actions, pero no está probado a fondo en el juego.
- Usa 3 mixins sobre clases internas de Chromeware (`Cyberpsycho`, `Cyberpsycho$Disguise` y `Humanity`): pueden romperse con otra versión. El rango de versión está limitado a 1.3.x.
- El GIF se estira a pantalla completa y se reduce a 640 px de ancho.
- Ajusta `averageImplants` con los ids reales de tus implantes (`chromeware:<id>`).
- Las ilusiones de Chromeware (Wither, Warden, mascotas muertas, otro jugador) no se tocan: siguen funcionando igual.
11. **Chip de Capri** (`chromeware_psychosis:capri_chip`): se usa con clic derecho (sin clinica). Animacion en primera persona: lo agarras y te lo insertas en el socket (2 s). Despues Capri aparece flotando detras de ti, rodeada de rayos rojos, verdes y morados. Aun sin habilidades.
12. **Kit de clinica** (`chromeware_psychosis:clinic_kit`): coloca de un clic una clinica armada (silla, brazo de Create y mecanismos). Receta sin forma: silla de cirugia + brazo mecanico + depot + mecanismo de precision + engranaje. Esta en la pestaña propia del addon y en Herramientas y utilidades.
