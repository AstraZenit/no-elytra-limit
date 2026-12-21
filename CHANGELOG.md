# Changelog

Todos los cambios importantes de **No Elytra Limit** se documentan en este archivo.

## [2.0.2] - 2026-12-21

### Añadido
- Ajuste `trailsEnabled` para activar o desactivar las estelas de elytra.
- Soporte de `trailsEnabled` en la configuración del cliente y en `no-elytra-limit-server.json`, con sincronización a los clientes.

### Cambiado
- Versión actualizada a `2.0.2`.

## [2.0.1] - 2026-12-21

### Cambiado
- Enlace de la página del mod actualizado de Modrinth a CurseForge.
- Versión del mod actualizada a `2.0.1`.
- El nombre de los archivos `.jar` ahora incluye la versión de Minecraft (`-<versión>`).

## [2.0.0] - 2026-12-20

Versión 2.0.0 disponible para **Minecraft 1.21.1, 1.21.2, 26.1.2 y 26.4.1** (Fabric).

### Añadido

#### Estelas de elytra
- Estelas visuales para las dos alas de la elytra de todos los jugadores visibles.
- Modos de color:
  - **Color fijo** con selector visual HSV (cuadrado saturación/brillo + barra de tono).
  - **Arcoíris RGB** animado.
  - **Degradado personalizado** con múltiples paradas de color (hasta 8), añadir/quitar paradas y elegir cada color.
- Paleta de colores predefinidos en el selector de color.
- Estilos de estela **Solid** (línea plana) y **Glow** (brillo suave con bordes difuminados).
- Duración de la estela configurable (incluido `-1` para duración infinita).
- Duración independiente para las estelas de otros jugadores (`0.1–30 s`).
- Sincronización por jugador del color, modo, degradado y estilo de estela entre cliente y servidor.

#### Sonic boom y audio supersónico
- **Sonic boom** al superar la velocidad supersónica configurable:
  - Partículas de sonic boom y ráfaga para todos los jugadores cercanos.
  - Onda de choque expansiva visible para jugadores dentro del radio configurado.
  - Tiempo de reenfriamiento (cooldown) y radio configurables.
- **Audio de velocidad** para el jugador local: capas de viento/rugido que aumentan con la velocidad.
- **Sonido de flyby** al pasar a gran velocidad cerca de otros jugadores, con volumen según la distancia.
- Retardo del sonido según la velocidad de propagación configurable.
- **Efecto Doppler** configurable (cambio de tono al acercarse o alejarse).
- Radio de flyby configurable (`2–10` bloques).

#### Rompe cristales
- Rompe bloques de vidrio al atravesarlos volando con elytra a más de `20 m/s`, permitiendo seguir el vuelo sin chocar.

#### Comandos
- Nuevo comando `/elytralimit`:
  - `/elytralimit on` y `/elytralimit off` — activar o desactivar el mod.
  - `/elytralimit status` — mostrar estado, velocidad máxima, multiplicador y speedometer.
  - `/elytralimit speedo` — activar o desactivar el speedometer.
  - `/elytralimit speed <valor>` — cambiar la velocidad máxima.
  - `/elytralimit multiplier <valor>` — cambiar el multiplicador de cohetes.

#### Configuración y servidor
- Configuración local persistente en `config/no-elytra-limit.properties`.
- Configuración de servidor dedicado en `config/no-elytra-limit-server.json` con:
  - `maxSpeed`, `rocketMultiplier`, `trailDuration`, `sonicBoomEnabled`, `dopplerEnabled`, `speedAudioEnabled`.
- Sincronización de la configuración del servidor hacia los clientes y bloqueo de las opciones gestionadas por el servidor en el menú de configuración.
- Menú de configuración ampliado en Mod Menu / Cloth Config con todas las opciones nuevas, tooltips y categorías **General** y **Sonic Boom & Audio**.

#### Localización y assets
- Traducciones completas en **30 locales** (variantes de inglés y español).
- Nuevos sonidos: `sonic_boom`, `flyby` y `speed_wind`.
- Nuevas texturas para la estela: `elytra_trail.png` y `elytra_trail_glow.png`.

### Cambiado
- La estela y la onda de choque usan renderizado emisivo sin iluminación direccional y geometría a doble cara.
- El menú de configuración usa textos traducidos en lugar de textos fijos.
- Mejor integración con servidores dedicados: las opciones críticas pueden quedar controladas por el servidor.

### Corregido
- Textos invisibles en la GUI por falta de canal alfa en los colores ARGB.
- Color oscuro de la estela por iluminación cardinal en el pipeline de renderizado.

## [1.1.0]

### Añadido
- Eliminación del límite de velocidad de la elytra.
- Aceleración progresiva con cohetes de fuegos artificiales.
- Opciones de velocidad máxima y multiplicador de cohetes en Mod Menu / Cloth Config.
