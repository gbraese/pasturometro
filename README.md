# Pasturómetro Android — 3.0 beta (fuentes)
Proyecto Android nativo Java, sin WebView ni navegación web. No requiere Internet para operar.
Android 8 o posterior, target Android 15. Para compilar: JDK 17, SDK Android 35, Gradle 8.9; comando gradle assembleDebug. GitHub Actions incluido para compilar en un repositorio independiente.
La medición por cámara es experimental y requiere comprobar la calibración física con el plato impreso. La ubicación depende de permisos y disponibilidad de GPS. Se implementa mapa local de coordenadas, no imágenes satelitales. Los datos no se sincronizan con la web ni Chacra. El código no se ha compilado ni probado aún en un dispositivo Android.
