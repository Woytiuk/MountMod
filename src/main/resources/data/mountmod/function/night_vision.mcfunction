# Runs as the nautilus once a second. Night vision flickers below 10 seconds, so it is kept above that.
execute on passengers if entity @s[type=minecraft:player] run effect give @s minecraft:night_vision 12 0 true
