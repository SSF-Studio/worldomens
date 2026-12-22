# Datos para subir cada archivo: World Omens 2.6.1

Minecraft 26.4.1, 26.1.2 y 1.21.11. Las versiones 1.21.1, 1.20.1, 1.18.2 y 1.16.5 siguen en la 2.6.0. Se sube únicamente a CurseForge: nueve jars al proyecto del mod y tres resource packs al proyecto World Omens Looks. En todos:

- **Release type:** Release
- **Environment:** marca *Server* y *Client*.
- Deja unos 60 segundos entre un archivo y el siguiente.

## Archivos

| Archivo | Display name | Loader | Game version | Java | Dependencias |
|---|---|---|---|---|---|
| `26.4.1/worldomens-fabric-26.4.1-2.6.1.jar` | World Omens 2.6.1 for Fabric 26.4.1 | Fabric | 26.4.1 | 25 | Fabric API (required), Fabric Loader 0.19.5+ |
| `26.4.1/worldomens-neoforge-26.4.1-2.6.1.jar` | World Omens 2.6.1 for NeoForge 26.4.1 | NeoForge | 26.4.1 | 25 | NeoForge 26.4.1.5-beta+ |
| `26.4.1/worldomens-forge-26.4.1-2.6.1.jar` | World Omens 2.6.1 for Forge 26.4.1 | Forge | 26.4.1 | 25 | Forge 68.0.1+ |
| `26.1.2/worldomens-fabric-26.1.2-2.6.1.jar` | World Omens 2.6.1 for Fabric 26.1.2 | Fabric | 26.1.2 | 25 | Fabric API (required), Fabric Loader 0.19.5+ |
| `26.1.2/worldomens-neoforge-26.1.2-2.6.1.jar` | World Omens 2.6.1 for NeoForge 26.1.2 | NeoForge | 26.1.2 | 25 | NeoForge 26.1.2.126+ |
| `26.1.2/worldomens-forge-26.1.2-2.6.1.jar` | World Omens 2.6.1 for Forge 26.1.2 | Forge | 26.1.2 | 25 | Forge 64.1.5+ |
| `1.21.11/worldomens-fabric-1.21.11-2.6.1.jar` | World Omens 2.6.1 for Fabric 1.21.11 | Fabric | 1.21.11 | 21 | Fabric API (required), Fabric Loader 0.19.5+ |
| `1.21.11/worldomens-neoforge-1.21.11-2.6.1.jar` | World Omens 2.6.1 for NeoForge 1.21.11 | NeoForge | 1.21.11 | 21 | NeoForge 21.11.48+ |
| `1.21.11/worldomens-forge-1.21.11-2.6.1.jar` | World Omens 2.6.1 for Forge 1.21.11 | Forge | 1.21.11 | 21 | Forge 61.2.4+ |
| `26.4.1/worldomens-2.6.1+26.4.1-resourcepack.zip` | World Omens Resource Pack 2.6.1 for 26.4.1 | — | 26.4.1 | — | — |
| `26.1.2/worldomens-2.6.1+26.1.2-resourcepack.zip` | World Omens Resource Pack 2.6.1 for 26.1.2 | — | 26.1.2 | — | — |
| `1.21.11/worldomens-2.6.1+1.21.11-resourcepack.zip` | World Omens Resource Pack 2.6.1 for 1.21.11 | — | 1.21.11 | — | — |

La relación con Fabric API se marca a mano en cada archivo de Fabric.

## Changelog para 26.4.1

```text
World Omens 2.6.1

- Now for Minecraft 26.4.1, on Fabric, NeoForge and Forge. Same content as 2.6.0.
- NeoForge for 26.4.1 is still a beta.
- Frostfang slows undead monsters but no longer freezes them: Minecraft now makes every undead mob immune to freezing.
- Fixed: soul soil, mossy stone bricks, cobbled deepslate and chiseled sandstone showed the missing texture as items.
- 2.6.0 is the last release for Minecraft 26.3.
```

## Changelog para 26.1.2 y 1.21.11

```text
World Omens 2.6.1

- Fixed: soul soil, mossy stone bricks, cobbled deepslate and chiseled sandstone showed the missing texture as items.
- Everything else is the same as in 2.6.0.
```

En los tres de Fabric, añade `- Requires Fabric API.`

## Comprobado

- Compilación de las siete versiones y del Forge de 1.20.1 con Gradle 9.9.0; el comprobador de paridad pasa.
- Pruebas del juego en Fabric: 70 en 26.4.1, 69 en 26.1.2 y 1.21.11, y 68 en 1.21.1 y 1.20.1.
- Los 12 archivos: versión, autoría, SHA-1 de cada pack y que existan todos los modelos que usan.
- 78 capturas del cliente en Fabric 26.4.1: criaturas, reliquias, huevos, lluvia de meteoritos, asedio y noche de luciérnagas.
- Servidor dedicado con `versions/smoketest` en 26.4.1: los 23 eventos y las criaturas pasan en Fabric, NeoForge y Forge. En Forge el script marca fallo por dos avisos ajenos al mod: el buscador de red local y la librería de hardware que falta en su entorno.
- Sin verificar: las cuatro texturas corregidas a la vista en 26.1.2 y 1.21.11, una partida jugada a mano, el cliente en NeoForge y Forge, y los jars finales fuera del entorno de desarrollo.
