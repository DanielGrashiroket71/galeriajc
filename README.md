# 📱 PRISMA Gallery v2.1

## Características completas:

### 🖼️ Galería
- Grid ajustable (2-5 columnas)
- Filtros: Todas, Favoritos, Fotos, Videos, Recientes
- Búsqueda en tiempo real
- Selección múltiple con barra de herramientas
- Visor pantalla completa con zoom con dedos y deslizamiento
- Menú contextual (mantener presionado)
- Marcar favoritos

### 📂 Álbumes  
- Crear álbumes con nombre e ícono
- Fijar álbumes importantes
- Renombrar/eliminar álbumes
- Vista de fotos por álbum
- Mover fotos a álbumes

### 🔐 Bóveda
- PIN de 4-6 dígitos
- Biometría deshabilitada: no se simula autenticación.
- **Carpetas dentro de la bóveda** (organización privada)
- Mover fotos entre carpetas
- Restaurar fotos a galería
- Lockout automático

### 📊 Almacenamiento
- Estimación del almacenamiento del sitio web, no de todo el dispositivo
- Desglose por: fotos, videos, bóveda, álbumes
- Barra de progreso con colores de alerta
- Actualización en tiempo real

### ⚙️ Ajustes
- Cambiar PIN de bóveda
- Biometría no disponible en la versión web
- Tamaño de grilla
- Exportar/importar configuración (no incluye archivos ni PIN)
- Limpiar todos los datos

---

## 📲 Cómo convertir a APK

### Opción 1: PWA Builder (RECOMENDADO - Gratis)
1. Sube el contenido de esta carpeta a un servidor web o GitHub Pages
2. Ve a https://www.pwabuilder.com
3. Ingresa la URL de tu sitio
4. Haz clic en "Android" → "Generate Package"
5. Descarga el APK firmado
6. Instala en tu Android habilitando "Fuentes desconocidas"

### Opción 2: Trusted Web Activity (TWA)
1. Necesitas Android Studio instalado
2. Instala: `npm install -g @bubblewrap/cli`
3. Ejecuta: `bubblewrap init --manifest https://tu-url.com/manifest.json`
4. Ejecuta: `bubblewrap build`
5. Obtén el APK en la carpeta `app/build/outputs/`

### Opción 3: WebView APK manual
Usa Android Studio para crear una app simple con WebView que cargue el index.html desde assets.

### Opción 4: Capacitor (más control)
```bash
npm install @capacitor/core @capacitor/cli
npx cap init "PRISMA Gallery" "com.prisma.gallery"
npm install @capacitor/android
npx cap add android
cp -r ./* android/app/src/main/assets/public/
npx cap open android
# Luego Build > Generate Signed Bundle/APK
```

---

## 🌐 Para subir a GitHub Pages (gratis):
1. Crea repositorio en github.com
2. Sube todos los archivos
3. Ve a Settings → Pages → Source: main branch
4. Tu URL será: https://danielgrashiroket71.github.io/galeriajc/

## Nota de privacidad
Los archivos importados se guardan como Blob en IndexedDB; la versión migra datos de localStorage sin borrarlos hasta confirmar el guardado. No se suben archivos a internet. La bóveda es un bloqueo visual por PIN, **no cifrado**; no es adecuada para datos sensibles. El navegador puede eliminar datos del sitio. Conserva tus originales. La PWA no accede automáticamente a toda la galería del teléfono.

## Verificación manual
1. Importa una foto y un vídeo; recarga y comprueba que ambos siguen disponibles y que el vídeo reproduce.
2. Crea un álbum con comillas y añade archivos; comprueba el menú de opciones.
3. Mueve una foto a la bóveda, cambia el PIN de 4 a 6 dígitos y verifica que se bloquea al salir o minimizar. El botón biométrico no debe abrir la bóveda.
4. Comprueba la instalación bajo `/galeriajc/` y recarga sin conexión después de la primera visita.
5. Exporta ajustes; verifica que no se exporta el PIN ni se reemplaza al importar.

## APK Android (v2.1)
La compilación de GitHub Actions genera un APK de prueba firmado para Android 8.0+ con una WebView local, selector de archivos del sistema e IndexedDB. No solicita acceso a Internet ni a toda la biblioteca multimedia. Descarga el APK en Releases o Actions. La clave debug es temporal por compilación; no desinstales una versión con datos sin conservar antes los originales. No se ha implementado el cifrado de la bóveda ni la biometría real. Para compilar localmente instala SDK 35 y build-tools 35.0.0 y ejecuta `bash android/build.sh`.
