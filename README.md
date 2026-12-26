# Don't Lose Your Cattle

Rebuild a pasture in Songs of Syx while keeping the herd on the map. Animals walk to the new pasture as construction progresses. If the planned pasture is too small or unreachable, the game warns you before you confirm. Surplus or stranded animals become Livestock if you proceed.

![Globdiens on their way to a new pasture](workshop/media/Globdien-migration.gif)

## Playing

Version 0.2.2 targets Songs of Syx 0.71.96 and requires [Polyphon 0.4.0](https://steamcommunity.com/sharedfiles/filedetails/?id=3777203913). Back up your save before editing a pasture. Leave a route open for the herd and keep the mod enabled until construction is complete and all animals have arrived.

## Performance

The mod calculates a shared path for the entire herd when you confirm reconstruction. Each animal then calculates its own short path once it reaches the new pasture to spread out naturally.

Unless a route becomes blocked, no continuous pathfinding is required. Animals follow the base game's usual wandering and grazing behavior, so the overall performance impact should be negligible.

## Building

Use JDK 21 and PowerShell. Set JAVA_HOME to your JDK directory or pass -Jdk. Supply the two JAR files from your own installations.

~~~powershell
./build.ps1 -GameJar "path/to/SongsOfSyx.jar" -PolyphonJar "path/to/Polyphon.jar"
~~~

The script runs the relocation policy tests and builds the mod under **dist/Don't Lose Your Cattle**. Copy that folder to your Songs of Syx mods directory for local use.

## License

The mod source is available under the [MIT License](LICENSE). The gameplay recording shows Songs of Syx. The license does not cover third-party game assets.
