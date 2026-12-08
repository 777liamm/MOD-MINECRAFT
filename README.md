# Heaven & Hell: The Two Systems — Fase 1

Minecraft 1.20.1 · Forge 47.3.0 · Java 17

## Compilar
1. Instala **JDK 17**.
2. En esta carpeta: `./gradlew build` (Windows: `gradlew build`).
   La primera vez descarga Forge/Minecraft y tarda varios minutos.
3. El `.jar` queda en `build/libs/heavenhell-0.1.0.jar`. Cópialo a la carpeta `mods` de tu cliente y de tu servidor.

Para probar sin instalar: `./gradlew runClient` y `./gradlew runServer`.
Puedes abrir la carpeta en IntelliJ IDEA e importarla como proyecto Gradle.

## Probar la Fase 1
1. Como operador: `/heavenhell give_key` (alias `/hh`) te da la **Llave del Despertar**.
2. Clic derecho con la llave: durante ~20 s (configurable) tiembla la cámara, caen rayos y llegan avisos [SISTEMA] a TODOS los jugadores.
3. Al terminar, a todos se les abre a la vez la pantalla de **Luz** y luego la de **Oscuridad** (Aceptar / Rechazar). Aceptar pide confirmación porque es permanente.
4. Los jugadores que entren después del despertar reciben su elección al conectarse.
5. Tecla **K** (configurable en Controles): abre la elección pendiente o el estado del sistema.
6. En el juego normal la llave aparece, con baja probabilidad, en cofres de estructuras (lista y probabilidad en `config/heavenhell-common.toml`).

## Comandos (operador)
- `/hh awaken` inicia la secuencia sin llave · `/hh reset_world` la reinicia
- `/hh status [jugador]` · `/hh open <jugador>` · `/hh reset <jugador>`
- `/hh setfaction <jugador> <light|darkness>` · `/hh give_key [jugador]`

## Notas de diseño
- El servidor decide todo: el cliente solo envía "quiero esta facción" y el servidor valida el estado.
- Datos por jugador en una capability (se conservan al morir); estado global del despertar en `SavedData` del mundo.
- Configuración cliente: notificaciones, temblor de cámara y overlay (por si molestan los destellos).

## Fase 1c: diseño por facción y sistema "amigo"
- **Diseño propio por facción**: sistema neutro (cian, con "!" y escuadras), Luz (placa dorada con filigrana y corona de alas) y Oscuridad (placa negra con espinas, gotas rojas y corona de cuernos). Afecta a las ventanas de elección, la de estado (tecla K) y las notificaciones.
- **Tu sistema te habla**: **Aurea** (Luz: cálida, cariñosa, con humor) y **Nyx** (Oscuridad: sarcástico, burlón, leal). Después de elegir camino deja el tono formal y se presenta; además te saluda al entrar, comenta cuando revivís, te avisa si te queda poca vida (máx. 1 vez por minuto) y te dice una frase al abrir la tecla K.
- Los textos están en `assets/heavenhell/lang/` (claves `voice.heavenhell.*`). Si agregás o quitás variantes, actualizá el conteo en `voice/VoiceLines.java`.
- Config de cliente: `voiceEnabled` apaga los comentarios del sistema y deja solo los avisos formales.
